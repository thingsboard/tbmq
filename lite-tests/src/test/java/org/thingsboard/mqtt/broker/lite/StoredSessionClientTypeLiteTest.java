/**
 * Copyright © 2016-2026 The Thingsboard Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.thingsboard.mqtt.broker.lite;

import org.eclipse.paho.mqttv5.client.IMqttMessageListener;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.MqttSubscription;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootContextLoader;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.thingsboard.mqtt.broker.adaptor.ProtoConverter;
import org.thingsboard.mqtt.broker.common.data.ClientSessionInfo;
import org.thingsboard.mqtt.broker.common.data.ClientType;
import org.thingsboard.mqtt.broker.controller.AbstractControllerTest;
import org.thingsboard.mqtt.broker.dao.store.BrokerStateStores;
import org.thingsboard.mqtt.broker.service.mqtt.client.session.ClientSessionCache;
import org.thingsboard.mqtt.broker.service.test.util.RestartingSpringJUnit4ClassRunner;
import org.thingsboard.mqtt.broker.service.test.util.SpringRestarter;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * A persistent session that an older build stored with another client type than DEVICE runs as DEVICE after a
 * restart: publishes that match its subscriptions are acknowledged and kept for it.
 */
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@ContextConfiguration(classes = StoredSessionClientTypeLiteTest.class, loader = SpringBootContextLoader.class)
@RunWith(RestartingSpringJUnit4ClassRunner.class)
public class StoredSessionClientTypeLiteTest extends AbstractControllerTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final String SUBSCRIBER = "stored-int-sub";
    private static final String TOPIC = "stored-int/data";

    @Autowired
    private ClientSessionCache clientSessionCache;
    @Autowired
    private BrokerStateStores stores;

    private final List<Object> clients = new ArrayList<>();

    @After
    public void closeClients() {
        clients.forEach(LiteTestClients::closeQuietly);
        clients.clear();
    }

    @Test
    public void aSessionStoredAsIntegrationRunsAsDeviceAfterARestart() throws Exception {
        MqttClient subscriber = client(SUBSCRIBER);
        subscriber.connect(persistent());
        subscriber.subscribe(new MqttSubscription[]{new MqttSubscription(TOPIC, 1)},
                new IMqttMessageListener[]{(topic, message) -> {}});
        subscriber.disconnect();
        await().atMost(TIMEOUT).until(() -> {
            ClientSessionInfo info = clientSessionCache.getClientSessionInfo(SUBSCRIBER);
            return info != null && !info.isConnected();
        });
        // the session as an older build stored it, with the type its credentials gave
        ClientSessionInfo asStoredBefore = clientSessionCache.getClientSessionInfo(SUBSCRIBER).toBuilder()
                .type(ClientType.INTEGRATION).build();
        stores.clientSessions().put(SUBSCRIBER, ProtoConverter.convertToClientSessionInfoProto(asStoredBefore).toByteArray());

        SpringRestarter.getInstance().restart();
        // the base class's teardown logs in through MockMvc, which must point at the restarted context
        mockMvc = null;
        setupWebTest();

        MqttAsyncClient publisher = new MqttAsyncClient(serverUri(), "stored-int-pub", new MemoryPersistence());
        clients.add(publisher);
        MqttConnectionOptions cleanStart = new MqttConnectionOptions();
        cleanStart.setCleanStart(true);
        publisher.connect(cleanStart).waitForCompletion(TIMEOUT.toMillis());
        IMqttToken token = publisher.publish(TOPIC, "kept".getBytes(StandardCharsets.UTF_8), 1, false);
        token.waitForCompletion(TIMEOUT.toMillis());
        assertThat(token.getException()).isNull();
        assertThat(token.getReasonCodes()).containsExactly(0);

        List<MqttMessage> received = new CopyOnWriteArrayList<>();
        MqttClient resumed = client(SUBSCRIBER);
        resumed.setCallback(new ReceivingCallback(received));
        resumed.connect(persistent());
        await().atMost(TIMEOUT).until(() -> !received.isEmpty());
        assertThat(received).singleElement().satisfies(message ->
                assertThat(new String(message.getPayload(), StandardCharsets.UTF_8)).isEqualTo("kept"));
    }

    private MqttClient client(String clientId) throws Exception {
        MqttClient client = new MqttClient(serverUri(), clientId, new MemoryPersistence());
        clients.add(client);
        return client;
    }

    private static MqttConnectionOptions persistent() {
        MqttConnectionOptions options = new MqttConnectionOptions();
        options.setCleanStart(false);
        options.setSessionExpiryInterval(3600L);
        return options;
    }

    private String serverUri() {
        return "tcp://localhost:" + mqttPort;
    }

    /**
     * Records the messages a resumed session receives without a subscribe call.
     */
    private record ReceivingCallback(List<MqttMessage> received) implements MqttCallback {

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            received.add(message);
        }

        @Override
        public void disconnected(MqttDisconnectResponse disconnectResponse) {
        }

        @Override
        public void mqttErrorOccurred(MqttException exception) {
        }

        @Override
        public void deliveryComplete(IMqttToken token) {
        }

        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
        }

        @Override
        public void authPacketArrived(int reasonCode, MqttProperties properties) {
        }

    }

}
