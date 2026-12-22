FROM eclipse-temurin:21-jre

ARG ACTIVEMQ_VERSION=6.2.10
ARG ACTIVEMQ_SHA512=89784176c6890cc3f766ea4b168852ee0ca8c9a8da9bc48ed7b585bad4ec2a1fd90f91a14a01f55ae50f8f91c28b16df27d32d26d778418bde239c8fdb72618e

ENV ACTIVEMQ_HOME=/opt/activemq

RUN curl -fsSL -o /tmp/activemq.tar.gz "https://archive.apache.org/dist/activemq/${ACTIVEMQ_VERSION}/apache-activemq-${ACTIVEMQ_VERSION}-bin.tar.gz" \
    && echo "${ACTIVEMQ_SHA512}  /tmp/activemq.tar.gz" | sha512sum -c - \
    && mkdir -p "${ACTIVEMQ_HOME}" \
    && tar -xzf /tmp/activemq.tar.gz -C "${ACTIVEMQ_HOME}" --strip-components=1 \
    && rm /tmp/activemq.tar.gz \
    && sed -i -e 's#name="host" value="127.0.0.1"#name="host" value="0.0.0.0"#' -e 's#<list><value>127.0.0.1</value></list>#<list><value>127.0.0.1</value><value>172.16.0.0/12</value><value>192.168.0.0/16</value></list>#' "${ACTIVEMQ_HOME}/conf/jetty.xml" \
    && useradd --system activemq \
    && mkdir -p "${ACTIVEMQ_HOME}/data" "${ACTIVEMQ_HOME}/tmp" \
    && chown -R activemq "${ACTIVEMQ_HOME}/conf" "${ACTIVEMQ_HOME}/data" "${ACTIVEMQ_HOME}/tmp"

COPY activemq.xml ${ACTIVEMQ_HOME}/conf/activemq.xml
COPY --chmod=755 entrypoint.sh /entrypoint.sh

USER activemq
EXPOSE 61616 8161
ENTRYPOINT ["/entrypoint.sh"]
