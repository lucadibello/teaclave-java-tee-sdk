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

# Teaclave Java TEE SDK Devcontainer

Builds the `base` stage of `tools/cicd/ubuntu-26.04/Dockerfile` (Ubuntu 26.04, SGX SDK 2.30,
GraalVM CE 25.6.5.1 / JDK 25 with `native-image`, Maven). amd64 only.

Requires Docker and the devcontainer CLI (`npm install -g @devcontainers/cli`). The container runs
privileged, so on an SGX host `/dev/sgx_*` show up inside it; without SGX (e.g. macOS) only
`MOCK_IN_SVM` works.

From this directory:

| Command | Description |
| :--- | :--- |
| `make devcontainer` | Build and start the container, then open a shell in it. |
| `make devcontainer-up` | Build and start the container. |
| `make devcontainer-down` | Remove the container. |

Inside the container, the SDK is built from the repository root with `make install` (installs it to
`/opt/javaenclave`) and tested with `make test`; `make help` lists the rest.

Anything else (editor, shell, tmux, ...) can be installed in the container with `apt-get`.
