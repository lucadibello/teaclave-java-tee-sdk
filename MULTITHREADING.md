# Multi-threading in the Teaclave Java TEE SDK (TEE_SDK mode)

This fork allows concurrent ECALLs from many host threads into one SGX enclave, and `Thread.start()`
inside the enclave. This document describes how threads are registered with the enclave's
GraalVM SubstrateVM (SVM) isolate, which is where the upstream SDK went wrong.

## 1. Thread identity inside the enclave

- SVM identifies an OS thread by `pthread_self()`. In the enclave, `pthread_self()` is shimmed to
  return the TCS's `thread_data` (`tee_sdk_symbol.c`; `sgx-stdc-ex` weakens libsgx_pthread's own
  `pthread_self` so the shim wins). **To SVM, a TCS is an OS thread.** The host thread that entered
  through it is invisible.
- `EnclavePrologue` calls `CEntryPointActions.enterAttachThread`. If an IsolateThread is already
  registered for the current OS thread (the TCS), SVM reuses it. Otherwise it attaches a new one
  (`graal_isolate.h`: "If the thread has already been attached, the call succeeds and also provides
  the thread's isolate thread structure").
- An ECALL leaves its IsolateThread attached (`STATUS_IN_NATIVE`) when it returns. The next ECALL
  on the same TCS, from any host thread, reuses it. So the isolate holds at most one IsolateThread
  per TCS that ever ran an ECALL. Threads in native state never block a GC safepoint.

No cache is needed on top of this. An earlier version of this fork kept a per-(TCS, host thread)
cache of IsolateThreads. Because the identity is the TCS, the host-thread key was meaningless, and
the cache could hand out an IsolateThread that an in-enclave thread had already freed (see 2).

## 2. In-enclave threads (`Thread.start()`)

`Thread.start()` -> SVM `pthread_create` -> `libsgx_pthread` → the untrusted runtime starts a host
thread, which enters the enclave through any free TCS** (`TCSPolicy` must be 1, UNBIND) and runs
SVM's start routine. That routine attaches with `enterAttachThread` and detaches when the thread
ends (`LeaveDetachThreadEpilogue`).

The missing piece was unregistration. If the worker's TCS still had an IsolateThread from an earlier
ECALL, SVM's start routine adopted it: the Java thread ran on another thread's IsolateThread and
freed it on exit. That IsolateThread could belong to an unrelated host thread or be the isolate's
primary thread, which the host later passed to the teardown call.

Fix (`tee_sdk_wrapper.c`): the enclave is linked with `-Wl,--wrap=pthread_create`
(`build_app/Makefile`). `__wrap_pthread_create` starts the thread through `tee_sdk_thread_start`,
which first unregisters (`graal_detach_thread`) any IsolateThread left on its TCS. That is safe
because the TCS belongs to the new thread until it ends. The worker then attaches a fresh,
isolate-started IsolateThread, and SVM detaches it when the thread ends.

Timed waits: SGX has no timed condition variable, and the old `pthread_cond_timedwait` shim returned
immediately, so `Thread.sleep`, `parkNanos` and `wait(ms)` in enclave threads busy-spun. The shim
now releases the mutex, sleeps on the host until the deadline (at most 1 ms per call), takes the
mutex back and lets the caller re-check its condition.

## 3. Teardown

`enclave_svm_isolate_destroy(isolate)` attaches the calling TCS and calls
`graal_detach_all_threads_and_tear_down_isolate` from there. Destroy may run on any host thread,
and the primary IsolateThread may already have been unregistered.

SVM's teardown detaches every thread attached from native (ECALL leftovers). It then interrupts
the in-enclave Java threads and **waits for them to exit, with no timeout** (`TearDownFailureNanos`
defaults to 0). A thread that ignores interrupts therefore makes `Enclave.destroy()` hang. Stop
background threads before destroying the enclave.

## 4. Limits and failure reporting

- `TCSNum` (`enclave_max_thread`, default 50) bounds everything running in the enclave at once:
  ECALLs plus in-enclave threads. With UNBIND, an ECALL that finds no free TCS fails with
  `SGX_ERROR_OUT_OF_TCS` (0x3003). The host JNI used to ignore the ECALL's `sgx_status_t` and turn
  this into an empty result. It now throws the matching `*Exception` with the code appended.
- The enclave copies results only into host buffers that `sgx_is_outside_enclave` accepts.
- Callbacks are passed per ECALL to `handleFrameworkException` (upstream kept them in a static field
  that concurrent ECALLs overwrote). `SecureRandom` entropy comes from `sgx_read_rand` directly
  (`NativeEnclaveRandom`). MOCK_IN_SVM keeps the JDK's `/dev/urandom` path and needs no stubs.

## 5. Testing

`test/host/.../TestEnclaveConcurrency` covers concurrent ECALLs, in-enclave threads, background
threads, thread churn and lifecycle races in every mode.
