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

package org.apache.teaclave.javasdk.test.common;

import org.apache.teaclave.javasdk.common.annotations.EnclaveService;

@EnclaveService
public interface LargeArrayService {
    /**
     * Allocates {@code rounds} arrays of {@code elements} longs, scribbles over each one and drops it,
     * forcing a GC every few rounds. Returns how many elements of the freshly allocated arrays were not zero.
     */
    long countDirtyElements(int elements, int rounds);

    /**
     * Same as {@link #countDirtyElements} with arrays of references, each element pointing to a fresh object.
     * Returns how many elements of the freshly allocated arrays were not null.
     */
    long countNonNullElements(int elements, int rounds);

    /**
     * Adds keys {@code [from, from + count)} to a HashMap kept by the service and returns its size.
     */
    int addKeys(int from, int count);
}
