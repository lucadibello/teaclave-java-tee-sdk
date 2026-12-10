// Licensed to the Apache Software Foundation (ASF) under one
// or more contributor license agreements.  See the NOTICE file
// distributed with this work for additional information
// regarding copyright ownership.  The ASF licenses this file
// to you under the Apache License, Version 2.0 (the
// "License"); you may not use this file except in compliance
// with the License.  You may obtain a copy of the License at
//
//   http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing,
// software distributed under the License is distributed on an
// "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
// KIND, either express or implied.  See the License for the
// specific language governing permissions and limitations
// under the License.

package org.apache.teaclave.javasdk.test.host;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.TimeUnit;
import org.apache.teaclave.javasdk.host.Enclave;
import org.apache.teaclave.javasdk.host.EnclaveFactory;
import org.apache.teaclave.javasdk.host.EnclaveType;
import org.apache.teaclave.javasdk.test.common.LargeArrayService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Arrays above the GC's large-array threshold (128 KiB) live in their own heap chunk; these tests check
 * that such arrays start out zeroed and that a map can grow well past the size whose table first needs one.
 */
@Timeout(
    value = 120,
    unit = TimeUnit.SECONDS,
    threadMode = Timeout.ThreadMode.SEPARATE_THREAD
)
public class TestEnclaveLargeArray {

    @BeforeEach
    final void before() {
        System.out.println("enter test case: " + this.getClass().getName());
    }

    @AfterEach
    final void after() {
        System.out.println("exit test case: " + this.getClass().getName());
    }

    @ParameterizedTest
    @EnumSource(value = EnclaveType.class, names = { "MOCK_IN_JVM", "MOCK_IN_SVM", "TEE_SDK" })
    void testLargeArraysAreZeroed(EnclaveType type) throws Exception {
        Enclave enclave = EnclaveFactory.create(type);
        try {
            LargeArrayService service = enclave.load(LargeArrayService.class).next();
            // 8 KiB .. 8 MiB per array, crossing the 128 KiB threshold.
            for (int elements = 1 << 10; elements <= 1 << 20; elements <<= 1) {
                assertEquals(0, service.countDirtyElements(elements, 16), "dirty long[" + elements + "]");
            }
            for (int elements = 1 << 10; elements <= 1 << 19; elements <<= 1) {
                assertEquals(0, service.countNonNullElements(elements, 8), "dirty Object[" + elements + "]");
            }
        } finally {
            enclave.destroy();
        }
    }

    @ParameterizedTest
    @EnumSource(value = EnclaveType.class, names = { "MOCK_IN_JVM", "MOCK_IN_SVM", "TEE_SDK" })
    void testHashMapGrowsPastLargeArrayThreshold(EnclaveType type) throws Exception {
        Enclave enclave = EnclaveFactory.create(type);
        try {
            LargeArrayService service = enclave.load(LargeArrayService.class).next();
            int total = 1 << 20;
            int batch = 1 << 12;
            for (int from = 0; from < total; from += batch) {
                assertEquals(from + batch, service.addKeys(from, batch));
            }
        } finally {
            enclave.destroy();
        }
    }
}
