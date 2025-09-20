package gg.mylittleplanet.two_factor_auth.event.proxy;

import com.google.gson.Gson;
import com.rabbitmq.client.Channel;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitEventBus;
import org.jetbrains.annotations.NotNull;

public class ProxyEventBus extends RabbitEventBus<ProxyEvent> {

    public ProxyEventBus(@NotNull String exchangeName, @NotNull Gson gson, @NotNull Channel channel, @NotNull String instanceId) {
        super(exchangeName, gson, channel, instanceId, ProxyEvent.class);
    }
}
