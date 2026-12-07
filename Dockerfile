# Reproducible environment for the AI-assisted SQA study. Build from the SQA-AI-Evaluation folder:
# docker build -t sqa-ai-evaluation .
# !! Check each ARG version exists (Maven Central / GitHub tags) -- the paper's Table I lists the intended ones.
FROM ubuntu:22.04
ENV DEBIAN_FRONTEND=noninteractive
ARG D4J_TAG=v3.0.1
ARG JACOCO_VERSION=0.8.15
ARG PIT_VERSION=1.30.0
ARG JUNIT_VERSION=4.13.2

RUN apt-get update && apt-get install -y --no-install-recommends \
    openjdk-11-jdk-headless maven git subversion perl cpanminus curl unzip ca-certificates \
    build-essential python3 python3-pip python3-venv nano && rm -rf /var/lib/apt/lists/*

# --- Defects4J (needs Java 11) ---
RUN git clone --depth 1 --branch ${D4J_TAG} https://github.com/rjust/defects4j /opt/defects4j \
 && cd /opt/defects4j && cpanm --installdeps . && ./init.sh
ENV D4J_HOME=/opt/defects4j
ENV PATH="${D4J_HOME}/framework/bin:${PATH}"

# --- JaCoCo agent + CLI ---
RUN mkdir -p /opt/jacoco && cd /opt/jacoco \
 && curl -fsSL -o jacocoagent.jar https://repo1.maven.org/maven2/org/jacoco/org.jacoco.agent/${JACOCO_VERSION}/org.jacoco.agent-${JACOCO_VERSION}-runtime.jar \
 && curl -fsSL -o jacococli.jar   https://repo1.maven.org/maven2/org/jacoco/org.jacoco.cli/${JACOCO_VERSION}/org.jacoco.cli-${JACOCO_VERSION}-nodeps.jar

# --- PIT (command line + all dependencies) ---
COPY tools/pit/pom.xml /opt/pit/pom.xml
RUN cd /opt/pit && mvn -q -Dpit.version=${PIT_VERSION} dependency:copy-dependencies -DoutputDirectory=/opt/pit/lib

# --- JUnit test runner used for every condition ---
COPY tools/java/SuiteRunner.java /opt/sqa/SuiteRunner.java
RUN mkdir -p /opt/sqa/suite_runner /opt/junit \
 && curl -fsSL -o /opt/junit/junit.jar https://repo1.maven.org/maven2/junit/junit/${JUNIT_VERSION}/junit-${JUNIT_VERSION}.jar \
 && curl -fsSL -o /opt/junit/hamcrest.jar https://repo1.maven.org/maven2/org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar \
 && javac -cp /opt/junit/junit.jar -d /opt/sqa/suite_runner /opt/sqa/SuiteRunner.java

# --- Python analysis stack ---
WORKDIR /app
COPY requirements.txt .
RUN pip3 install --no-cache-dir -r requirements.txt
COPY . /app
ENV PYTHONPATH=/app
CMD ["bash"]
