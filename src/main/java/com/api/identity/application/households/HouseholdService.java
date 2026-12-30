package com.api.identity.application.households;

import org.springframework.transaction.annotation.Isolation;
import java.util.Locale;
import java.util.List;
import java.time.LocalDateTime;
import java.time.Duration;
import com.api.identity.shared.ratelimit.RateLimiterService;
import com.api.identity.domain.households.HouseholdInvitationRepository;
import com.api.identity.dto.households.HouseholdInvitationDTO;
import com.api.identity.shared.exception.RateLimitExceededException;
import com.api.identity.domain.households.HouseholdInvitation;
import com.api.identity.domain.households.Household;
import com.api.identity.domain.households.HouseholdMember;
import com.api.identity.domain.users.User;
import com.api.identity.shared.exception.BusinessException;
import com.api.identity.shared.exception.EntityAlreadyExistsException;
import com.api.identity.shared.exception.EntityNotFoundException;
import com.api.identity.shared.exception.PermissionDeniedException;
import com.api.identity.dto.households.HouseholdDTO;
import com.api.identity.dto.households.HouseholdMemberDTO;
import com.api.identity.domain.households.HouseholdMemberRepository;
import com.api.identity.domain.households.HouseholdRepository;
import com.api.identity.domain.users.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Household hierarchy rules (single place). Level 0 is the most powerful; a higher number means less power.
 * A caller manages a target only if caller.level <= MANAGE_MAX_LEVEL and caller.level < target.level,
 * and any level it assigns must be > caller.level.
 */
@Service
@RequiredArgsConstructor
public class HouseholdService {

    static final int MANAGE_MAX_LEVEL = 1;
    private static final int MAX_INVITATIONS_PER_HOUR = 20;
    private static final int INVITATION_EXPIRY_DAYS = 7;

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final HouseholdInvitationRepository invitationRepository;
    private final RateLimiterService rateLimiterService;

    @Transactional(readOnly = true)
    public HouseholdDTO get(String callerEmail) {
        return toDto(caller(callerEmail));
    }

    @Transactional
    public HouseholdDTO create(String callerEmail, String name) {
        User user = findUser(callerEmail);
        if (memberRepository.existsByUserId(user.getId())) {
            throw new EntityAlreadyExistsException("El usuario ya pertenece a un hogar");
        }
        Household household = householdRepository.save(Household.builder().name(name).build());
        HouseholdMember me = memberRepository.save(
                HouseholdMember.builder().household(household).user(user).level(0).build());
        return toDto(me);
    }

    /** Invites by email: nobody joins without accepting, and the answer never depends on the account existing. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public HouseholdDTO addMember(String callerEmail, String email, int level) {
        lock(callerEmail);
        HouseholdMember caller = caller(callerEmail);
        requireCanManageMembers(caller);
        requireAssignable(caller, level);
        if (!rateLimiterService.tryAcquire("rate-limit:household-invitations:" + callerEmail,
                MAX_INVITATIONS_PER_HOUR, Duration.ofHours(1))) {
            throw new RateLimitExceededException("Alcanzaste el límite de invitaciones. Probá de nuevo más tarde.");
        }
        String invitee = email.strip().toLowerCase(Locale.ROOT);
        Household household = caller.getHousehold();
        // Only reveals the caller's own member list, which they can already read.
        if (memberRepository.findByUserEmail(invitee)
                .filter(m -> m.getHousehold().getId().equals(household.getId()))
                .isPresent()) {
            throw new EntityAlreadyExistsException("Esa persona ya es parte del hogar");
        }
        HouseholdInvitation invitation = invitationRepository.findByHouseholdIdAndEmail(household.getId(), invitee)
                .orElseGet(() -> HouseholdInvitation.builder().household(household).email(invitee).build());
        invitation.setLevel(level);
        invitation.setInvitedBy(caller.getUser());
        invitation.setExpiresAt(LocalDateTime.now().plusDays(INVITATION_EXPIRY_DAYS));
        invitationRepository.save(invitation);
        return toDto(caller);
    }

    @Transactional(readOnly = true)
    public List<HouseholdInvitationDTO> invitationsFor(String callerEmail) {
        return invitationRepository.findByEmailAndExpiresAtAfter(callerEmail, LocalDateTime.now()).stream()
                .map(HouseholdService::toDto)
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public HouseholdDTO accept(String callerEmail, Long invitationId) {
        HouseholdInvitation invitation = invitationRepository.findById(invitationId)
                .filter(i -> i.getEmail().equalsIgnoreCase(callerEmail) && i.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new EntityNotFoundException("Invitacion inexistente o vencida"));
        Household household = invitation.getHousehold();
        lockWhilePending(household, invitationId);
        User user = findUser(callerEmail);
        if (memberRepository.existsByUserId(user.getId())) {
            throw new EntityAlreadyExistsException("El usuario ya pertenece a un hogar");
        }
        // The inviter may have left or been demoted since.
        boolean stillAllowed = memberRepository.findByUserId(invitation.getInvitedBy().getId())
                .filter(m -> m.getHousehold().getId().equals(household.getId()))
                .filter(m -> canManageMembers(m) && m.getLevel() < invitation.getLevel())
                .isPresent();
        if (!stillAllowed) {
            throw new BusinessException("La invitacion ya no es valida: pedi una nueva");
        }
        HouseholdMember me = memberRepository.save(
                HouseholdMember.builder().household(household).user(user).level(invitation.getLevel()).build());
        invitationRepository.delete(invitation);
        return toDto(me);
    }

    /** The invitee rejects it, or a manager of that household cancels it. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void removeInvitation(String callerEmail, Long invitationId) {
        HouseholdInvitation invitation = invitationRepository.findById(invitationId)
                .filter(i -> i.getEmail().equalsIgnoreCase(callerEmail) || memberRepository.findByUserEmail(callerEmail)
                        .filter(m -> m.getHousehold().getId().equals(i.getHousehold().getId()))
                        .filter(HouseholdService::canManageMembers)
                        .isPresent())
                .orElseThrow(() -> new EntityNotFoundException("Invitacion inexistente"));
        lockWhilePending(invitation.getHousehold(), invitationId);
        invitationRepository.delete(invitation);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public HouseholdDTO changeLevel(String callerEmail, Long userId, int level) {
        lock(callerEmail);
        HouseholdMember caller = caller(callerEmail);
        HouseholdMember target = target(caller, userId);
        requireCanManage(caller, target);
        requireAssignable(caller, level);
        target.setLevel(level);
        return toDto(caller);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public HouseholdDTO removeMember(String callerEmail, Long userId) {
        lock(callerEmail);
        HouseholdMember caller = caller(callerEmail);
        HouseholdMember target = target(caller, userId);
        requireCanManage(caller, target);
        memberRepository.delete(target);
        return toDto(caller);
    }

    /** Any member may leave, so being added by someone else is never permanent. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void leave(String callerEmail) {
        lock(callerEmail);
        HouseholdMember me = caller(callerEmail);
        Household household = me.getHousehold();
        var others = memberRepository.findByHouseholdIdOrderByLevelAscIdAsc(household.getId()).stream()
                .filter(m -> !m.getId().equals(me.getId()))
                .toList();
        if (!others.isEmpty() && canManageMembers(me) && others.stream().noneMatch(HouseholdService::canManageMembers)) {
            throw new BusinessException("Sos la unica persona que puede administrar el hogar");
        }
        memberRepository.delete(me);
        if (others.isEmpty()) {
            householdRepository.delete(household);
        }
    }

    /**
     * Must run before any other read: two managers leaving at once would each still see the other one.
     * READ_COMMITTED makes the reads after the lock see what the previous holder committed.
     */
    private void lock(String callerEmail) {
        householdRepository.lockByMemberEmail(callerEmail);
    }

    /** Accept, reject and cancel race for the same row: whoever gets the lock second finds it gone. */
    private void lockWhilePending(Household household, Long invitationId) {
        householdRepository.lockById(household.getId());
        if (!invitationRepository.existsById(invitationId)) {
            throw new EntityNotFoundException("Invitacion inexistente o vencida");
        }
    }

    private HouseholdMember caller(String email) {
        return memberRepository.findByUserEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("El usuario no pertenece a un hogar"));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado: " + email));
    }

    private HouseholdMember target(HouseholdMember caller, Long userId) {
        return memberRepository.findByUserId(userId)
                .filter(m -> m.getHousehold().getId().equals(caller.getHousehold().getId()))
                .orElseThrow(() -> new EntityNotFoundException("El miembro no pertenece al hogar"));
    }

    private static boolean canManageMembers(HouseholdMember caller) {
        return caller.getLevel() <= MANAGE_MAX_LEVEL;
    }

    private static boolean canManage(HouseholdMember caller, HouseholdMember target) {
        return canManageMembers(caller) && caller.getLevel() < target.getLevel();
    }

    private static void requireCanManageMembers(HouseholdMember caller) {
        if (!canManageMembers(caller)) {
            throw new PermissionDeniedException("No tenes permiso para administrar el hogar");
        }
    }

    private static void requireCanManage(HouseholdMember caller, HouseholdMember target) {
        if (!canManage(caller, target)) {
            throw new PermissionDeniedException("No tenes permiso para administrar a este miembro");
        }
    }

    private static void requireAssignable(HouseholdMember caller, int level) {
        if (level < 0 || level <= caller.getLevel()) {
            throw new BusinessException("Nivel invalido: debe ser mayor al tuyo");
        }
    }

    private HouseholdDTO toDto(HouseholdMember caller) {
        Household household = caller.getHousehold();
        var members = memberRepository.findByHouseholdIdOrderByLevelAscIdAsc(household.getId()).stream()
                .map(m -> new HouseholdMemberDTO(
                        m.getUser().getId(),
                        m.getUser().getEmail(),
                        m.getUser().getGivenName(),
                        m.getUser().getFamilyName(),
                        m.getLevel(),
                        m.getUser().getId().equals(caller.getUser().getId()),
                        caller.getLevel() < m.getLevel(),
                        canManage(caller, m)))
                .toList();
        var invitations = canManageMembers(caller)
                ? invitationRepository.findByHouseholdIdAndExpiresAtAfter(household.getId(), LocalDateTime.now()).stream()
                        .map(HouseholdService::toDto)
                        .toList()
                : List.<HouseholdInvitationDTO>of();
        return new HouseholdDTO(household.getId(), household.getName(), canManageMembers(caller), members, invitations);
    }

    private static HouseholdInvitationDTO toDto(HouseholdInvitation invitation) {
        return new HouseholdInvitationDTO(invitation.getId(), invitation.getHousehold().getName(), invitation.getEmail(),
                invitation.getInvitedBy().getEmail(), invitation.getLevel());
    }
}
