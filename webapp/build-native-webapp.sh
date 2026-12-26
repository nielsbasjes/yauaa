#!/usr/bin/env bash
set -euo pipefail

SCRIPTDIR="$( cd "$( dirname "${BASH_SOURCE[0]}" )" >/dev/null && pwd )"
echo "PWD: ${SCRIPTDIR}"
cd "${SCRIPTDIR}" || ( echo "This should not be possible" ; exit 1 )
PROJECT_ROOT=$(cd .. && pwd)

USER_NAME="$(id -un)"
USER_ID="$(id -u)"
GROUP_ID="$(id -g)"
USER_HOME="/home/${USER_NAME}"

PROJECT_DIR="${USER_HOME}/yauaa-native-build"

TARGET_DIR=${PROJECT_DIR}/webapp/target/

IMAGE="container-registry.oracle.com/graalvm/native-image:25i6-muslib"
USER_IMAGE="graalvm-native-image-${USER_NAME}"

# This must exist at the start
[ -d "${HOME}/.m2" ] || ( echo "The ~/.m2 must exist before we start." ; exit 1 )

docker pull ${IMAGE}

USER_SPECIFIC_DOCKER_FILE="${PROJECT_ROOT}/webapp/target/___UserSpecificDockerfile"

cat - > "${USER_SPECIFIC_DOCKER_FILE}" << UserSpecificDocker
FROM ${IMAGE}
RUN getent group  "${GROUP_ID}"  >/dev/null || groupadd --gid "${GROUP_ID}" "${USER_NAME}"
RUN getent passwd "${USER_NAME}" >/dev/null || useradd --non-unique --uid "${USER_ID}" --gid "${GROUP_ID}" --home-dir "${HOME}" --shell /bin/bash "${USER_NAME}"
UserSpecificDocker

docker build -t "${USER_IMAGE}" -f "${USER_SPECIFIC_DOCKER_FILE}" .

buildStatus=$?

if [ ${buildStatus} -ne 0 ];
then
    echo "Building the user specific docker image failed."
    exit ${buildStatus}
fi

DOCKER_SOCKET_MOUNT=""
if [ -S /var/run/docker.sock ];
then
  DOCKER_SOCKET_MOUNT="-v /var/run/docker.sock:/var/run/docker.sock"
  echo "Enabling Docker support with the docker build environment."
else
  echo "There is NO Docker support with the docker build environment."
fi

DOCKER_INTERACTIVE=""
if [[ -t 0 ]];
then
  DOCKER_INTERACTIVE="-i -t"
fi

# Start as root only to create the matching user, then drop to that user to build Yauaa
docker run --rm ${DOCKER_INTERACTIVE}         \
    --volume "${PROJECT_ROOT}:${PROJECT_DIR}" \
    --volume "${HOME}/.m2:${USER_HOME}/.m2"   \
    ${DOCKER_SOCKET_MOUNT}                    \
    --workdir "${PROJECT_DIR}"                \
    --user "${USER}"                          \
    --env "USER_NAME=${USER_NAME}"            \
    --env "USER_ID=${USER_ID}"                \
    --env "GROUP_ID=${GROUP_ID}"              \
    --env "HOME=${USER_HOME}"                 \
    --env "PROJECT_DIR=${PROJECT_DIR}"        \
    --entrypoint bash                         \
    "${USER_IMAGE}"                                                                          \
    -c '
        set -euo pipefail
        ./mvnw -f webapp/pom.xml \
            -Pnative,native-image-in-container \
            -Dexec.skip=true \
            -DskipTests \
            package
    '
