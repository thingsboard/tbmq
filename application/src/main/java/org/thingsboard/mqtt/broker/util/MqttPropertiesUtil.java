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
package org.thingsboard.mqtt.broker.util;

import io.netty.handler.codec.mqtt.MqttProperties;
import io.netty.handler.codec.mqtt.MqttProperties.IntegerProperty;
import org.thingsboard.mqtt.broker.common.data.BrokerConstants;
import org.thingsboard.mqtt.broker.common.data.DevicePublishMsg;
import org.thingsboard.mqtt.broker.common.data.mqtt.MsgExpiryResult;
import org.thingsboard.mqtt.broker.common.data.util.BytesUtil;
import org.thingsboard.mqtt.broker.queue.TbQueueMsgHeaders;
import org.thingsboard.mqtt.broker.queue.common.DefaultTbQueueMsgHeaders;
import org.thingsboard.mqtt.broker.service.mqtt.PublishMsg;
import org.thingsboard.mqtt.broker.service.mqtt.retain.RetainedMsg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class MqttPropertiesUtil {

    /**
     * Expiry helpful methods
     */

    public static boolean isRetainedMsgExpired(RetainedMsg retainedMsg, long currentTs) {
        return getMsgExpiryResult(retainedMsg, currentTs).isExpired();
    }

    public static boolean isRetainedMsgNotExpired(RetainedMsg retainedMsg, long currentTs) {
        return !isRetainedMsgExpired(retainedMsg, currentTs);
    }

    /**
     * Get properties
     */

    public static MqttProperties.IntegerProperty getPubExpiryIntervalProperty(RetainedMsg retainedMsg) {
        return getPubExpiryIntervalProperty(retainedMsg.getProperties());
    }

    public static MqttProperties.IntegerProperty getPubExpiryIntervalProperty(PublishMsg publishMsg) {
        return getPubExpiryIntervalProperty(publishMsg.getProperties());
    }

    public static MqttProperties.IntegerProperty getPubExpiryIntervalProperty(DevicePublishMsg devicePublishMsg) {
        return getPubExpiryIntervalProperty(devicePublishMsg.getProperties());
    }

    public static MqttProperties.IntegerProperty getPubExpiryIntervalProperty(MqttProperties properties) {
        return getIntegerProperty(properties, BrokerConstants.PUB_EXPIRY_INTERVAL_PROP_ID);
    }

    public static MqttProperties.IntegerProperty getTopicAliasMaxProperty(MqttProperties properties) {
        return getIntegerProperty(properties, BrokerConstants.TOPIC_ALIAS_MAX_PROP_ID);
    }

    public static int getRequestResponseInfoPropertyValue(MqttProperties properties) {
        MqttProperties.IntegerProperty requestResponseInfoProp = getIntegerProperty(properties, BrokerConstants.REQUEST_RESPONSE_INFO_PROP_ID);
        return requestResponseInfoProp == null ? 0 : requestResponseInfoProp.value();
    }

    public static MqttProperties.IntegerProperty getSubscriptionIdProperty(MqttProperties properties) {
        return getIntegerProperty(properties, BrokerConstants.SUBSCRIPTION_IDENTIFIER_PROP_ID);
    }

    public static List<Integer> getSubscriptionIds(MqttProperties properties) {
        List<MqttProperties.IntegerProperty> integerProperties = getIntegerProperties(properties, BrokerConstants.SUBSCRIPTION_IDENTIFIER_PROP_ID);
        if (integerProperties.isEmpty()) {
            return Collections.emptyList();
        }
        List<Integer> subscriptionIds = new ArrayList<>(integerProperties.size());
        integerProperties.forEach(integerProperty -> subscriptionIds.add(integerProperty.value()));
        return subscriptionIds;
    }

    public static int getSubscriptionIdValue(MqttProperties properties) {
        MqttProperties.IntegerProperty integerProperty = getIntegerProperty(properties, BrokerConstants.SUBSCRIPTION_IDENTIFIER_PROP_ID);
        return integerProperty != null ? integerProperty.value() : -1;
    }

    public static MqttProperties.IntegerProperty getSessionExpiryIntervalProperty(MqttProperties properties) {
        return getIntegerProperty(properties, BrokerConstants.SESSION_EXPIRY_INTERVAL_PROP_ID);
    }

    public static int getConnectSessionExpiryIntervalValue(MqttProperties properties, int maxExpiryInterval) {
        IntegerProperty property = getSessionExpiryIntervalProperty(properties);
        return property != null ? capSessionExpiryInterval(property.value(), maxExpiryInterval) : 0;
    }

    public static int getDisconnectSessionExpiryIntervalValue(MqttProperties properties, int maxExpiryInterval) {
        IntegerProperty property = getSessionExpiryIntervalProperty(properties);
        return property != null ? capSessionExpiryInterval(property.value(), maxExpiryInterval) : -1;
    }

    /**
     * The Session Expiry Interval is a Four Byte Integer, i.e. unsigned [MQTT-5 1.5.3]: netty's signed int turns
     * 0xFFFFFFFF ("never expires") into -1, which means "not set" here, and every value of 2^31 or more into a negative one.
     */
    private static int capSessionExpiryInterval(int value, int maxExpiryInterval) {
        return (int) Math.min(Integer.toUnsignedLong(value), maxExpiryInterval);
    }

    public static MqttProperties.IntegerProperty getTopicAliasProperty(MqttProperties properties) {
        return getIntegerProperty(properties, BrokerConstants.TOPIC_ALIAS_PROP_ID);
    }

    public static MqttProperties.IntegerProperty getPayloadFormatIndicatorProperty(MqttProperties mqttProperties) {
        return getIntegerProperty(mqttProperties, BrokerConstants.PAYLOAD_FORMAT_INDICATOR_PROP_ID);
    }

    public static Integer getPayloadFormatIndicatorValue(MqttProperties mqttProperties) {
        MqttProperties.IntegerProperty payloadFormatProperty = getPayloadFormatIndicatorProperty(mqttProperties);
        return payloadFormatProperty == null ? null : payloadFormatProperty.value();
    }

    public static MqttProperties.IntegerProperty getWillDelayProperty(MqttProperties mqttProperties) {
        return (MqttProperties.IntegerProperty) mqttProperties.getProperty(BrokerConstants.WILL_DELAY_INTERVAL_PROP_ID);
    }

    public static MqttProperties.StringProperty getContentTypeProperty(MqttProperties mqttProperties) {
        return (MqttProperties.StringProperty) mqttProperties.getProperty(BrokerConstants.CONTENT_TYPE_PROP_ID);
    }

    public static String getContentTypeValue(MqttProperties mqttProperties) {
        MqttProperties.StringProperty contentTypeProperty = getContentTypeProperty(mqttProperties);
        return contentTypeProperty == null ? null : contentTypeProperty.value();
    }

    public static MqttProperties.BinaryProperty getCorrelationDataProperty(MqttProperties mqttProperties) {
        return (MqttProperties.BinaryProperty) mqttProperties.getProperty(BrokerConstants.CORRELATION_DATA_PROP_ID);
    }

    public static MqttProperties.StringProperty getResponseTopicProperty(MqttProperties mqttProperties) {
        return (MqttProperties.StringProperty) mqttProperties.getProperty(BrokerConstants.RESPONSE_TOPIC_PROP_ID);
    }

    public static String getResponseTopicValue(MqttProperties mqttProperties) {
        MqttProperties.StringProperty property = getResponseTopicProperty(mqttProperties);
        return property == null ? null : property.value();
    }

    public static byte[] getCorrelationDataValue(MqttProperties mqttProperties) {
        MqttProperties.BinaryProperty property = getCorrelationDataProperty(mqttProperties);
        return property == null ? null : property.value();
    }

    public static int getReceiveMaxValue(MqttProperties mqttProperties) {
        MqttProperties.IntegerProperty property = getIntegerProperty(mqttProperties, BrokerConstants.RECEIVE_MAXIMUM_PROP_ID);
        return property == null ? BrokerConstants.DEFAULT_RECEIVE_MAXIMUM : property.value();
    }

    private static MqttProperties.IntegerProperty getIntegerProperty(MqttProperties properties, int propertyId) {
        MqttProperties.MqttProperty property = properties.getProperty(propertyId);
        return property != null ? (MqttProperties.IntegerProperty) property : null;
    }

    @SuppressWarnings("unchecked")
    private static List<MqttProperties.IntegerProperty> getIntegerProperties(MqttProperties properties, int propertyId) {
        return (List<MqttProperties.IntegerProperty>) properties.getProperties(propertyId);
    }

    public static MqttProperties.UserProperties getUserProperties(PublishMsg publishMsg) {
        return getUserProperties(publishMsg.getProperties());
    }

    public static MqttProperties.UserProperties getUserProperties(MqttProperties properties) {
        return (MqttProperties.UserProperties) properties.getProperty(BrokerConstants.USER_PROPERTY_PROP_ID);
    }

    /*Auth properties*/

    private static MqttProperties.StringProperty getAuthenticationMethodProperty(MqttProperties mqttProperties) {
        return (MqttProperties.StringProperty) mqttProperties.getProperty(BrokerConstants.AUTHENTICATION_METHOD_PROP_ID);
    }

    private static MqttProperties.BinaryProperty getAuthenticationDataProperty(MqttProperties mqttProperties) {
        return (MqttProperties.BinaryProperty) mqttProperties.getProperty(BrokerConstants.AUTHENTICATION_DATA_PROP_ID);
    }

    public static String getAuthenticationMethodValue(MqttProperties mqttProperties) {
        MqttProperties.StringProperty property = getAuthenticationMethodProperty(mqttProperties);
        return property == null ? null : property.value();
    }

    public static byte[] getAuthenticationDataValue(MqttProperties mqttProperties) {
        MqttProperties.BinaryProperty property = getAuthenticationDataProperty(mqttProperties);
        return property == null ? null : property.value();
    }

    /**
     * Add properties
     */

    public static void addTopicAliasToProps(MqttProperties properties, int topicAlias) {
        properties.add(new MqttProperties.IntegerProperty(BrokerConstants.TOPIC_ALIAS_PROP_ID, topicAlias));
    }

    public static void addPayloadFormatIndicatorToProps(MqttProperties properties, int payloadFormatIndicator) {
        properties.add(new MqttProperties.IntegerProperty(BrokerConstants.PAYLOAD_FORMAT_INDICATOR_PROP_ID, payloadFormatIndicator));
    }

    public static void addContentTypeToProps(MqttProperties properties, String contentType) {
        properties.add(new MqttProperties.StringProperty(BrokerConstants.CONTENT_TYPE_PROP_ID, contentType));
    }

    public static void addResponseTopicToProps(MqttProperties properties, String responseTopic) {
        properties.add(new MqttProperties.StringProperty(BrokerConstants.RESPONSE_TOPIC_PROP_ID, responseTopic));
    }

    public static void addCorrelationDataToProps(MqttProperties properties, byte[] correlationData) {
        properties.add(new MqttProperties.BinaryProperty(BrokerConstants.CORRELATION_DATA_PROP_ID, correlationData));
    }

    public static void addMsgExpiryIntervalToProps(MqttProperties properties, TbQueueMsgHeaders headers) {
        byte[] bytes = headers.get(BrokerConstants.MESSAGE_EXPIRY_INTERVAL);
        if (bytes != null) {
            int messageExpiryInterval = BytesUtil.bytesToInteger(bytes);
            properties.add(
                    new MqttProperties.IntegerProperty(BrokerConstants.PUB_EXPIRY_INTERVAL_PROP_ID, messageExpiryInterval)
            );
        }
    }

    public static void addMsgExpiryIntervalToProps(MqttProperties properties, int messageExpiryInterval) {
        properties.add(new MqttProperties.IntegerProperty(BrokerConstants.PUB_EXPIRY_INTERVAL_PROP_ID, messageExpiryInterval));
    }

    public static void addSubscriptionIdToProps(MqttProperties properties, int subscriptionId) {
        if (subscriptionId > 0) {
            properties.add(new MqttProperties.IntegerProperty(BrokerConstants.SUBSCRIPTION_IDENTIFIER_PROP_ID, subscriptionId));
        }
    }

    public static void addAssignedClientIdToProps(MqttProperties properties, String assignedClientId) {
        properties.add(new MqttProperties.StringProperty(
                BrokerConstants.ASSIGNED_CLIENT_IDENTIFIER_PROP_ID,
                assignedClientId)
        );
    }

    public static void addKeepAliveTimeToProps(MqttProperties properties, int keepAliveTimeSeconds) {
        properties.add(new MqttProperties.IntegerProperty(
                BrokerConstants.SERVER_KEEP_ALIVE_PROP_ID,
                keepAliveTimeSeconds)
        );
    }

    public static void addSubsIdentifierAvailableToProps(MqttProperties properties) {
        properties.add(new MqttProperties.IntegerProperty(
                BrokerConstants.SUBSCRIPTION_IDENTIFIER_AVAILABLE_PROP_ID,
                1)
        );
    }

    public static void addMaxPacketSizeToProps(MqttProperties properties, int maxPacketSize) {
        properties.add(new MqttProperties.IntegerProperty(BrokerConstants.MAXIMUM_PACKET_SIZE_PROP_ID, maxPacketSize));
    }

    public static void addSessionExpiryIntervalToProps(MqttProperties properties, int sessionExpiryInterval) {
        properties.add(new MqttProperties.IntegerProperty(
                BrokerConstants.SESSION_EXPIRY_INTERVAL_PROP_ID,
                sessionExpiryInterval)
        );
    }

    public static void addMaxTopicAliasToProps(MqttProperties properties, int maxTopicAlias) {
        properties.add(new MqttProperties.IntegerProperty(BrokerConstants.TOPIC_ALIAS_MAX_PROP_ID, maxTopicAlias));
    }

    public static void addResponseInfoToProps(MqttProperties properties, String responseInfo) {
        properties.add(new MqttProperties.StringProperty(BrokerConstants.RESPONSE_INFORMATION_PROP_ID, responseInfo));
    }

    public static void addReceiveMaxToProps(MqttProperties properties, int receiveMax) {
        properties.add(new MqttProperties.IntegerProperty(BrokerConstants.RECEIVE_MAXIMUM_PROP_ID, receiveMax));
    }

    public static void addAuthMethodToProps(MqttProperties properties, String authMethod) {
        properties.add(new MqttProperties.StringProperty(BrokerConstants.AUTHENTICATION_METHOD_PROP_ID, authMethod));
    }

    public static void addAuthDataToProps(MqttProperties properties, byte[] authData) {
        properties.add(new MqttProperties.BinaryProperty(BrokerConstants.AUTHENTICATION_DATA_PROP_ID, authData));
    }

    /**
     * Helpful methods
     */

    /**
     * @return the headers of a message the Server received at {@code receivedTs}. A message with a Message Expiry Interval
     * also carries {@code receivedTs} as its created time: the time the message waits in the Server is counted from it
     * [MQTT-3.3.2-6], not from the time the message reaches a persistence queue.
     */
    public static DefaultTbQueueMsgHeaders createHeaders(PublishMsg publishMsg, long receivedTs) {
        DefaultTbQueueMsgHeaders headers = createHeaders(publishMsg.getProperties());
        if (headers.get(BrokerConstants.MESSAGE_EXPIRY_INTERVAL) != null) {
            headers.put(BrokerConstants.CREATED_TIME, BytesUtil.longToBytes(receivedTs));
        }
        return headers;
    }

    public static DefaultTbQueueMsgHeaders createHeaders(DevicePublishMsg devicePublishMsg) {
        return createHeaders(devicePublishMsg.getProperties());
    }

    public static DefaultTbQueueMsgHeaders createHeaders(MqttProperties properties) {
        DefaultTbQueueMsgHeaders headers = new DefaultTbQueueMsgHeaders();
        MqttProperties.IntegerProperty pubExpiryIntervalProperty = getPubExpiryIntervalProperty(properties);
        if (pubExpiryIntervalProperty != null) {
            headers.put(BrokerConstants.MESSAGE_EXPIRY_INTERVAL, BytesUtil.integerToBytes(pubExpiryIntervalProperty.value()));
        }
        return headers;
    }

    public static MsgExpiryResult getMsgExpiryResult(RetainedMsg retainedMsg, long currentTs) {
        return getMsgExpiryResult(retainedMsg.getProperties(), retainedMsg.getCreatedTime(), currentTs);
    }

    public static MsgExpiryResult getMsgExpiryResult(DevicePublishMsg publishMsg, long currentTs) {
        return getMsgExpiryResult(publishMsg.getProperties(), publishMsg.getTime(), currentTs);
    }

    public static MsgExpiryResult getMsgExpiryResult(MqttProperties properties, long createdTime, long currentTs) {
        MqttProperties.IntegerProperty pubExpiryIntervalProperty = getPubExpiryIntervalProperty(properties);
        if (pubExpiryIntervalProperty == null) {
            return new MsgExpiryResult(false, false, 0);
        }
        return getMsgExpiryResult(pubExpiryIntervalProperty.value(), createdTime, currentTs);
    }

    /**
     * @return the expiry of a message received at {@code createdTime} with a Message Expiry Interval of
     * {@code messageExpiryInterval} seconds; an interval of 0 stays 0 and never expires here. The interval is a Four
     * Byte Integer, i.e. unsigned [MQTT-5 1.5.3]: netty reads it into a signed int, so 0xFFFFFFFF arrives as -1 and every
     * value of 2^31 or more as a negative one. The interval left goes back into an int the same way, and netty writes
     * it unsigned.
     */
    public static MsgExpiryResult getMsgExpiryResult(int messageExpiryInterval, long createdTime, long currentTs) {
        if (messageExpiryInterval == 0) {
            return new MsgExpiryResult(true, false, 0);
        }
        long publishMsgExpiryInterval = calculatePublishMsgExpiryInterval(createdTime, messageExpiryInterval, currentTs);
        if (publishMsgExpiryInterval < 0) {
            return new MsgExpiryResult(true, true, 0);
        } else {
            return new MsgExpiryResult(true, false, msToSeconds(publishMsgExpiryInterval));
        }
    }

    public static MsgExpiryResult getMsgExpiryResult(TbQueueMsgHeaders headers, long currentTs) {
        int messageExpiryInterval;
        long createdTime;

        byte[] messageExpiryBytes = headers.get(BrokerConstants.MESSAGE_EXPIRY_INTERVAL);
        if (messageExpiryBytes == null) {
            return new MsgExpiryResult(false, false, 0);
        } else {
            messageExpiryInterval = BytesUtil.bytesToInteger(messageExpiryBytes);
            if (messageExpiryInterval == 0) {
                return new MsgExpiryResult(true, false, 0);
            }
        }

        byte[] createdTimeBytes = headers.get(BrokerConstants.CREATED_TIME);
        if (createdTimeBytes == null) {
            return new MsgExpiryResult(true, false, messageExpiryInterval);
        } else {
            createdTime = BytesUtil.bytesToLong(createdTimeBytes);
        }

        return getMsgExpiryResult(messageExpiryInterval, createdTime, currentTs);
    }

    // The PUBLISH packet sent to a Client by the Server MUST contain a Message Expiry Interval set to the received value
    // minus the time that the Application Message has been waiting in the Server. A createdTime ahead of currentTs (it may
    // come from another node's clock) counts as no wait, so the result never exceeds the received value.
    private static long calculatePublishMsgExpiryInterval(long createdTime, int messageExpiryInterval, long currentTs) {
        long waitedMs = Math.max(0, currentTs - createdTime);
        return TimeUnit.SECONDS.toMillis(Integer.toUnsignedLong(messageExpiryInterval)) - waitedMs;
    }

    /**
     * @return the whole seconds as an unsigned int; they fit, as they never exceed the unsigned interval they come from
     */
    private static int msToSeconds(long value) {
        return (int) TimeUnit.MILLISECONDS.toSeconds(value);
    }

    public static MqttProperties getMqttProperties(PublishMsg publishMsg) {
        MqttProperties properties = new MqttProperties();
        MqttProperties.UserProperties userProperties = getUserProperties(publishMsg);
        if (userProperties != null) {
            properties.add(userProperties);
        }
        MqttProperties.IntegerProperty pubExpiryIntervalProperty = getPubExpiryIntervalProperty(publishMsg);
        if (pubExpiryIntervalProperty != null) {
            properties.add(pubExpiryIntervalProperty);
        }
        MqttProperties.IntegerProperty payloadFormatProperty = getPayloadFormatIndicatorProperty(publishMsg.getProperties());
        if (payloadFormatProperty != null) {
            properties.add(payloadFormatProperty);
        }
        MqttProperties.StringProperty contentTypeProperty = getContentTypeProperty(publishMsg.getProperties());
        if (contentTypeProperty != null) {
            properties.add(contentTypeProperty);
        }
        MqttProperties.StringProperty responseTopicProperty = getResponseTopicProperty(publishMsg.getProperties());
        if (responseTopicProperty != null) {
            properties.add(responseTopicProperty);
        }
        MqttProperties.BinaryProperty correlationDataProperty = getCorrelationDataProperty(publishMsg.getProperties());
        if (correlationDataProperty != null) {
            properties.add(correlationDataProperty);
        }
        return properties;
    }

    public static MqttProperties copyProps(MqttProperties source) {
        MqttProperties properties = new MqttProperties();
        source.listAll().forEach(properties::add);
        return properties;
    }

}
