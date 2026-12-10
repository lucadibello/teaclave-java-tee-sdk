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

package org.apache.teaclave.javasdk.test.enclave;

import java.util.HashMap;
import java.util.Map;

import org.apache.teaclave.javasdk.test.common.LargeArrayService;

import com.google.auto.service.AutoService;

@AutoService(LargeArrayService.class)
public class LargeArrayServiceImpl implements LargeArrayService {
    private final Map<Long, long[]> map = new HashMap<>();

    @Override
    public long countDirtyElements(int elements, int rounds) {
        long dirty = 0;
        for (int r = 0; r < rounds; r++) {
            long[] array = new long[elements];
            for (int i = 0; i < array.length; i++) {
                if (array[i] != 0) {
                    dirty++;
                }
                array[i] = 0x5A5A5A5A5A5A5A5AL ^ i;
            }
            if (r % 4 == 3) {
                System.gc();
            }
        }
        return dirty;
    }

    @Override
    public long countNonNullElements(int elements, int rounds) {
        long dirty = 0;
        for (int r = 0; r < rounds; r++) {
            Object[] array = new Object[elements];
            for (int i = 0; i < array.length; i++) {
                if (array[i] != null) {
                    dirty++;
                }
                array[i] = new int[]{i};
            }
            if (r % 4 == 3) {
                System.gc();
            }
        }
        return dirty;
    }

    @Override
    public int addKeys(int from, int count) {
        for (long key = from; key < (long) from + count; key++) {
            map.computeIfAbsent(key, k -> new long[2])[0]++;
        }
        return map.size();
    }
}
