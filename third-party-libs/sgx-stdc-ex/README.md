<!--
 Licensed to the Apache Software Foundation (ASF) under one or more
 contributor license agreements.  See the NOTICE file distributed with
 this work for additional information regarding copyright ownership.
 The ASF licenses this file to You under the Apache License, Version 2.0
 (the "License"); you may not use this file except in compliance with
 the License.  You may obtain a copy of the License at

      http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
-->

# sgx-stdc-ex

The TEE_SDK enclave links `libsgx_tstdc_ex.a` / `libsgx_ustdc_ex.a` and imports `sgx_stdc_ex.edl`
(a POSIX layer: files, sockets, epoll, `mmap`, ... forwarded to the host via OCALLs). Intel only
shipped it in the [linux-sgx](https://github.com/intel/linux-sgx) tag `stdc_ex_1.0` (= `sgx_2.17.1`
+ one commit). Stock SDKs never had it, so newer SDKs (2.30, Ubuntu 26.04) can't build the enclave.

This directory rebuilds that layer against a stock Intel SGX SDK:

| Path | Source |
| --- | --- |
| `tlibc_ex/`, `ulibc_ex/`, `sgx_stdc_ex.edl` | `stdc_ex_1.0`: `sdk/libc_ex/*`, `common/inc/sgx_stdc_ex.edl` (unmodified) |
| `include/` | `stdc_ex_1.0`: `common/inc/tlibc/*` added/changed by the commit. `stdlib.h` is merged with SDK 2.30's version (`posix_memalign`, `aligned_alloc`) |
| `internal/` | [confidential-computing.sgx.sdk](https://github.com/intel/confidential-computing.sgx.sdk) at `sgx_2.30`: internal headers + `se_trace.c` needed by `tlibc_ex` |

```sh
make install SGX_SDK=/opt/teesdk/sgxsdk
```

`install` copies the libraries, EDL and headers into the SDK and weakens `pthread_self` in
`libsgx_pthread.a`, as the `stdc_ex_1.0` commit did, so the TEE SDK's own `pthread_self` wins.

## Licenses

The third-party files keep their original headers unchanged; the repository `LICENSE` lists them per file.

| License | Files |
| --- | --- |
| BSD-3-Clause, Intel ([`LICENSE-sgx-sdk.txt`](../../licenses/LICENSE-sgx-sdk.txt)) | Files with an Intel header, plus `include/sys/{file,mman,poll,select,socket}.h`, which have no header in `stdc_ex_1.0` either and fall under linux-sgx's top-level `License.txt` |
| MIT, Open Enclave SDK ([`LICENSE-openenclave.txt`](../../licenses/LICENSE-openenclave.txt)) | Files with an Open Enclave header: Intel's `libc_ex` took them from the Open Enclave SDK |
| BSD-3-Clause, UC Regents ([`LICENSE-bsd-ucb.txt`](../../licenses/LICENSE-bsd-ucb.txt)) | `include/{stdio,stdlib,unistd}.h`, `include/sys/types.h`: BSD libc headers from Intel's trusted libc |
| Apache-2.0 | `Makefile`, this README |
