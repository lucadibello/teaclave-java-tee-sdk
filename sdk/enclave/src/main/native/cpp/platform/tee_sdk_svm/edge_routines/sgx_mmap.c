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

#include <stdint.h>
#include <stdio.h>
#include <assert.h>
#include <errno.h>
#include <string.h>
#include <sys/mman.h>

#include "unistd.h"
#include "sgx_mmap.h"

// get memory physical page size in enclave.
long physical_page_size() {
    TRACE_SYMBOL_CALL();
    return getpagesize();
}

// get memory physical page number in enclave.
long physical_page_number() {
    TRACE_SYMBOL_CALL();
    return get_heap_size() / getpagesize();
}

// get memory virtual page size in enclave.
long virtual_page_size() {
    TRACE_SYMBOL_CALL();
    return getpagesize();
}

/*
 * The SVM heap maps its memory through PosixVirtualMemoryProvider:
 *  - reserve:  mmap(NULL, n, PROT_NONE, MAP_PRIVATE|MAP_ANON|MAP_NORESERVE)          flags 0x4022
 *  - commit:   mmap(addr, n, PROT_READ|PROT_WRITE, MAP_FIXED|MAP_PRIVATE|MAP_ANON)   flags 0x32
 *  - uncommit: mmap(addr, n, PROT_NONE, MAP_FIXED|MAP_PRIVATE|MAP_ANON|MAP_NORESERVE) flags 0x4032
 *  - free:     munmap(addr, n)
 * Without EDMM, enclave pages cannot be reserved and committed separately, so a reservation takes
 * real memory from the enclave heap and commit/uncommit work inside it.
 */
#define SVM_MAP_RESERVE  (MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE)
#define SVM_MAP_COMMIT   (MAP_FIXED | MAP_PRIVATE | MAP_ANONYMOUS)
#define SVM_MAP_UNCOMMIT (MAP_FIXED | MAP_PRIVATE | MAP_ANONYMOUS | MAP_NORESERVE)

void* mmap(void *hint, size_t size, int prot, int flags, int fd, off_t offset) {
    TRACE_SYMBOL_CALL();
    (void)fd;
    (void)offset;
    void *ptr = MAP_FAILED;
    if (flags == SVM_MAP_RESERVE || (flags == (MAP_PRIVATE | MAP_ANONYMOUS) && hint == NULL && prot == (PROT_READ | PROT_WRITE))) {
        // Allocate (zeroed) enclave memory. ts_mmap only supports private anonymous read/write mappings.
        ptr = _mmap(hint, size, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    } else if (flags == SVM_MAP_COMMIT && hint != NULL) {
        // MAP_FIXED replaces the range with fresh zero pages. The SVM heap relies on that: it hands
        // out newly committed memory as large-array chunks without clearing it, and the range may
        // have held objects before. The pages are already in the enclave, so clear them here.
        memset(hint, 0, size);
        ptr = hint;
    } else if (flags == SVM_MAP_UNCOMMIT && hint != NULL && prot == PROT_NONE) {
        // The pages stay in the reservation; the next commit clears them.
        ptr = hint;
    } else {
        if (enable_trace_symbol_calling == 0x1) printf("Teaclave Java TEE SDK Warning: unsupported mmap operation in tee sdk enclave: %p, size is: %zu, prot is: 0x%x, flags is: 0x%x.\n", hint, size, prot, flags);
        ASSERT();
        errno = EINVAL;
    }
    if (enable_trace_symbol_calling == 0x1) printf("Teaclave Java TEE SDK Warning: mmap operation in tee sdk enclave: %p, ptr is: %p, size is: %zu, prot is: 0x%x, flags is: 0x%x.\n", hint, ptr, size, prot, flags);
    return ptr;
}

int munmap(void *addr, size_t size) {
    TRACE_SYMBOL_CALL();
    if (enable_trace_symbol_calling == 0x1) printf("Teaclave Java TEE SDK Warning: unmmap operation in tee sdk enclave: addr is: %p, size is: %zu\n", addr, size);
    return _munmap(addr, size);
}

/*
 * Size of the address space the SVM heap reserves at isolate creation (-XX:ReservedAddressSpaceSize).
 * By default it asks for at least 32 GiB, which cannot come out of the enclave heap. Give it the
 * enclave heap minus room for native allocations (ECALL buffers, SVM bookkeeping, mmap metadata).
 */
size_t svm_reserved_address_space_size(void) {
    const size_t mib = 1024 * 1024;
    size_t heap = get_heap_size();
    size_t native = heap / 4;
    if (native < 32 * mib) native = 32 * mib;
    if (native > 256 * mib) native = 256 * mib;
    if (native > heap / 2) native = heap / 2;
    return (heap - native) & ~(mib - 1);
}
