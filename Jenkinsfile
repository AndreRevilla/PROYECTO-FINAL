pipeline {
    agent any

    environment {
        SONAR_HOST_URL = 'http://sonarqube:9000'
        APP_URL        = 'http://app:8030'
        SELENIUM_REMOTE_URL = 'http://selenium:4444/wd/hub'
    }

    stages {
        stage('1. Checkout') {
            steps {
                checkout scm
            }
        }

        stage('2. Build') {
            steps {
                sh './gradlew clean bootJar -x test'
            }
        }

        stage('3. Start Test Infrastructure') {
            steps {
                sh '''
                    docker compose -p ci-test -f ci/docker-compose.test.yml down -v || true
                    docker compose -p ci-test -f ci/docker-compose.test.yml up -d --build --wait
                    ./ci/init-db.sh
                    docker network connect ci-test_default $(hostname) || true
                '''
            }
        }

        stage('4. Unit & Integration Tests (JaCoCo)') {
            steps {
                sh './gradlew test jacocoTestReport'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'build/test-results/test/*.xml'
                }
            }
        }

        stage('5. Static Analysis (SonarQube)') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        ./gradlew sonar \
                          -Dsonar.projectKey=proyecto-final-mooc \
                          -Dsonar.projectName="Proyecto Final MOOC" \
                          -Dsonar.java.binaries=build/classes \
                          -Dsonar.coverage.jacoco.xmlReportPaths=build/reports/jacoco/test/jacocoTestReport.xml
                    '''
                }
            }
        }

        stage('6. Functional UI Tests (Selenium)') {
            steps {
                sh 'mvn -f selenium-tests/pom.xml test'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'selenium-tests/target/surefire-reports/*.xml'
                }
            }
        }

        stage('7. API Contract Tests (REST Assured)') {
            steps {
                sh 'mvn -f api-tests/pom.xml test'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'api-tests/target/surefire-reports/*.xml'
                }
            }
        }

        stage('8. Performance Tests (Apache JMeter)') {
            steps {
                sh '''
                    docker run --rm --volumes-from $(hostname) alpine rm -rf "${WORKSPACE}/performance-tests/report" "${WORKSPACE}/performance-tests/results.jtl"
                    mkdir -p performance-tests/report
                    docker run --rm --network ci-test_default \
                      --volumes-from $(hostname) -w "${WORKSPACE}/performance-tests" \
                      justb4/jmeter:latest \
                      -n -t mooc_load_test.jmx \
                      -JTARGET_HOST=app \
                      -JTARGET_PORT=8030 \
                      -l results.jtl \
                      -e -o report
                '''
            }
        }

        stage('9. Security Scan (OWASP ZAP)') {
 	   steps {
 	       sh '''
        	docker run --rm --volumes-from $(hostname) alpine rm -rf "${WORKSPACE}/security-tests"
            	mkdir -p security-tests
            	chmod 777 security-tests

            	# Ruta real en el host del volumen montado en /var/jenkins_home
            	HOST_HOME=$(docker inspect $(hostname) \
              	--format '{{range .Mounts}}{{if eq .Destination "/var/jenkins_home"}}{{.Source}}{{end}}{{end}}')
            	[ -n "$HOST_HOME" ] || { echo "No se encontró el mount de /var/jenkins_home"; exit 1; }

            	HOST_WS="${HOST_HOME}${WORKSPACE#/var/jenkins_home}"
            	echo "ZAP bind mount: ${HOST_WS}/security-tests -> /zap/wrk"

            	docker run --rm --network ci-test_default -u 0 \
              	-v "${HOST_WS}/security-tests:/zap/wrk:rw" \
              	ghcr.io/zaproxy/zaproxy:stable \
              	zap-baseline.py -t http://app:8030 -r zap-report.html -J zap-report.json -I
       		'''
	    }
	}

        stage('10. Deploy Production Container') {
            steps {
                sh '''
                    docker rm -f mooc-prod-app || true
                    docker run -d \
                      --name mooc-prod-app \
                      --network ci-test_default \
                      -p 8031:8030 \
                      ci-test-app:latest
                    for i in $(seq 1 20); do
                      if curl -sf http://mooc-prod-app:8030/health-check >/dev/null; then
                        echo "Despliegue productivo verificado en puerto 8031 (contenedor mooc-prod-app)"
                        curl -s http://mooc-prod-app:8030/health-check
                        exit 0
                      fi
                      sleep 2
                    done
                    echo "Timeout esperando el contenedor productivo"
                    exit 1
                '''
            }
        }
    }

    post {
        always {
            sh 'docker network disconnect ci-test_default $(hostname) || true'
            archiveArtifacts artifacts: 'docs/openapi.yaml, performance-tests/results.jtl, performance-tests/report/**, security-tests/**', allowEmptyArchive: true
        }
    }
}
