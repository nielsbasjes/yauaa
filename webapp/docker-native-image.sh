#!/usr/bin/env bash
#
# Yet Another UserAgent Analyzer
# Copyright (C) 2013-2026 Niels Basjes
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
# https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#

set -euo pipefail

# This must exist at the start
[ -d "${HOME}/.m2" ] || ( echo "The ~/.m2 must exist before we start." ; exit 1 )

SCRIPTDIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" >/dev/null && pwd )"
cd "${SCRIPTDIR}" || ( echo "This should not be possible" ; exit 1 )

# ==========================================
# 1. We recreate the same directory structure INSIDE the docker image
PROJECT_ROOT=$(cd .. && pwd)
MVN_MODULE_DIR="${PROJECT_ROOT}/webapp"
MVN_MODULE_TARGET_DIR=${MVN_MODULE_DIR}/target/

# ==========================================
# 2. Who is running this?
USER_NAME="$(id -un)"
USER_ID="$(id -u)"
GROUP_ID="$(id -g)"

# ==========================================
# 3. What native-image docker image should we use?
DOCKER_NATIVE_IMAGE="container-registry.oracle.com/graalvm/native-image:25i6-muslib"

# ==========================================
# 4. Pull in the base image and create a user specific layer on top of that
docker pull ${DOCKER_NATIVE_IMAGE} > /dev/null 2>&1

USER_IMAGE="graalvm-native-image:${USER_NAME}"

USER_SPECIFIC_DOCKER_FILE="${MVN_MODULE_TARGET_DIR}/NativeImageBuild_UserSpecificDockerfile"

cat - > "${USER_SPECIFIC_DOCKER_FILE}" << UserSpecificDocker
FROM ${DOCKER_NATIVE_IMAGE}
RUN getent group  "${GROUP_ID}"  >/dev/null || groupadd --gid "${GROUP_ID}" "${USER_NAME}"
RUN getent passwd "${USER_NAME}" >/dev/null || useradd --non-unique --uid "${USER_ID}" --gid "${GROUP_ID}" --home-dir "${HOME}" --shell /bin/bash "${USER_NAME}"
UserSpecificDocker

docker build -t "${USER_IMAGE}" -f "${USER_SPECIFIC_DOCKER_FILE}" . > /dev/null 2>&1

buildStatus=$?

if [ ${buildStatus} -ne 0 ];
then
    echo "Building the user specific docker image failed."
echo "6"
    exit ${buildStatus}
fi

# ==========================================
# 5. Prepare the docker parameters
DOCKER_INTERACTIVE=()
if [[ -t 0 ]];
then
  DOCKER_INTERACTIVE=(-ti)
fi

# ==========================================
# 6. Run native-image inside docker with all relevant project directories "the same".
docker run --rm "${DOCKER_INTERACTIVE[@]}"     \
    --volume "${PROJECT_ROOT}:${PROJECT_ROOT}" \
    --volume "${HOME}/.m2:${HOME}/.m2"         \
    --workdir "${MVN_MODULE_DIR}"              \
    --user "${USER}"                           \
    "${USER_IMAGE}"                            \
    "$@"
