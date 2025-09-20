package gg.mylittleplanet.two_factor_auth.event.proxy;

import gg.mylittleplanet.event.impl.rabbitmq.RabbitEvent;
import gg.mylittleplanet.two_factor_auth.MLP2FA;
import org.jetbrains.annotations.NotNull;

/**
 * Base class for all events that are sent to the proxy.
 * This is done so proxy can do certain actions like block proxy commands on 2FA setup.
 */
public abstract class ProxyEvent implements RabbitEvent {

    @Override
    public @NotNull String getInstanceId() {
        return MLP2FA.INSTANCE.getServerId();
    }
}
