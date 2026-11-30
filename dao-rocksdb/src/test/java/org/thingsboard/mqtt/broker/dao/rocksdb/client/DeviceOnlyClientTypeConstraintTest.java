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
package org.thingsboard.mqtt.broker.dao.rocksdb.client;

import org.junit.jupiter.api.Test;
import org.thingsboard.mqtt.broker.common.data.ClientType;
import org.thingsboard.mqtt.broker.exception.DataValidationException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeviceOnlyClientTypeConstraintTest {

    private final DeviceOnlyClientTypeConstraint constraint = new DeviceOnlyClientTypeConstraint();

    @Test
    void refusesEveryTypeButDevice() {
        assertThatThrownBy(() -> constraint.check(ClientType.APPLICATION)).isInstanceOf(DataValidationException.class)
                .hasMessage("APPLICATION clients are not supported in TBMQ Lite");
        assertThatThrownBy(() -> constraint.check(ClientType.INTEGRATION)).isInstanceOf(DataValidationException.class)
                .hasMessage("INTEGRATION clients are not supported in TBMQ Lite");
        assertThatCode(() -> constraint.check(ClientType.DEVICE)).doesNotThrowAnyException();
        assertThatCode(() -> constraint.check(null)).doesNotThrowAnyException();
    }

}
