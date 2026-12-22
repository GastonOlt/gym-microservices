#!/bin/sh
set -eu
: "${ACTIVEMQ_USER:?}" "${ACTIVEMQ_PASSWORD:?}"
export ACTIVEMQ_USER ACTIVEMQ_PASSWORD
echo "${ACTIVEMQ_USER}=${ACTIVEMQ_PASSWORD}" > "${ACTIVEMQ_HOME}/conf/users.properties"
echo "admins=${ACTIVEMQ_USER}" > "${ACTIVEMQ_HOME}/conf/groups.properties"
exec "${ACTIVEMQ_HOME}/bin/activemq" console
