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

Files keep their original license headers (Intel BSD-3-Clause, Open Enclave MIT).
