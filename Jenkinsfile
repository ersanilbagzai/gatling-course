// Lecture 16.4: the same quality gate as .github/workflows/perf-gate.yml, as a Jenkins declarative pipeline.
// Needs: a JDK 25 named "temurin-25" in Manage Jenkins > Tools, git and curl on the agent,
// and the HTML Publisher plugin for the "Gatling report" link.
pipeline {
  agent any

  tools {
    jdk 'temurin-25'
  }

  parameters {
    string(name: 'GATE_RATE', defaultValue: '1.5', description: 'Checkout shoppers arriving per second')
    string(name: 'GATE_DURATION', defaultValue: '30', description: 'Seconds of load')
    string(name: 'SLOW_SEARCH_MS', defaultValue: '0', description: 'Extra ms on every ShopLite search (1000 = break the contract)')
    string(name: 'SHOPLITE_GIT_URL', defaultValue: '', description: 'Clone URL of your ShopLite repository')
  }

  options {
    timeout(time: 20, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '20'))
  }

  environment {
    // Read by Protocols (lecture 16.2). Parameters above become environment variables too
    SHOPLITE_URL = 'http://localhost:8080'
  }

  stages {
    stage('Build ShopLite') {
      steps {
        sh '''
          rm -rf shoplite
          git clone --depth 1 "$SHOPLITE_GIT_URL" shoplite
          cd shoplite && ./mvnw -B -q package -DskipTests
        '''
      }
    }
    stage('Quality gate') {
      steps {
        // One sh step: Jenkins may stop background processes when a step ends, so ShopLite lives inside this one
        sh '''
          java -jar shoplite/target/shoplite-1.0.0.jar --shoplite.bottleneck.slow-search-ms="$SLOW_SEARCH_MS" > shoplite.log 2>&1 &
          SHOPLITE_PID=$!
          trap 'kill $SHOPLITE_PID' EXIT
          for i in $(seq 1 60); do curl -sf "$SHOPLITE_URL/actuator/health" | grep -q '"UP"' && break; sleep 2; done
          ./mvnw -B gatling:test \
            -Dgatling.simulationClass=shoplite.ci.CheckoutGateSimulation \
            -Dgatling.conf.file=gatling-ci.conf \
            -Dgatling.runDescription="Jenkins build $BUILD_NUMBER, $GATE_RATE/s for $GATE_DURATION s, slow search $SLOW_SEARCH_MS ms"
        '''
      }
    }
  }

  post {
    always {
      // Keep every report folder, red or green
      archiveArtifacts artifacts: 'target/gatling/**, shoplite.log', allowEmptyArchive: true
      // Copy the newest report to a fixed folder, so HTML Publisher can link to it
      sh 'rm -rf gatling-report && cp -R "$(ls -td target/gatling/*/ | head -1)" gatling-report || true'
      publishHTML(target: [
        reportDir: 'gatling-report',
        reportFiles: 'index.html',
        reportName: 'Gatling report',
        keepAll: true,
        alwaysLinkToLastBuild: true,
        allowMissing: true
      ])
    }
  }
}
