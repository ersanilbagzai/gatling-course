# Jenkins with the plugins that our pipeline needs. Build from the course folder:
#   docker build -t shoplite-jenkins:1.0 jenkins
FROM jenkins/jenkins:2.580.3-lts-jdk25
RUN jenkins-plugin-cli --plugins workflow-aggregator htmlpublisher
COPY create-job.groovy /usr/share/jenkins/ref/init.groovy.d/create-job.groovy
