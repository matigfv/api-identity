package com.api.identity.shared.config;

import com.api.identity.event.workspaces.InvitationAcceptedEvent;
import com.api.identity.event.workspaces.InvitationCreatedEvent;
import com.api.identity.event.workspaces.MemberRemovedEvent;
import org.springframework.aot.hint.MemberCategory;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;

public class WebBindingRuntimeHints implements RuntimeHintsRegistrar {

    private static final Class<?>[] RECORD_TYPES = {
            InvitationCreatedEvent.class,
            InvitationAcceptedEvent.class,
            MemberRemovedEvent.class,
    };

    @Override
    public void registerHints(RuntimeHints hints, ClassLoader classLoader) {
        for (Class<?> type : RECORD_TYPES) {
            hints.reflection().registerType(type, MemberCategory.INVOKE_DECLARED_CONSTRUCTORS,
                    MemberCategory.INVOKE_DECLARED_METHODS);
        }
    }
}
