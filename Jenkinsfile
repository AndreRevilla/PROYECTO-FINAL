// Pipeline CI/CD – Proyecto Final Ingeniería de Software II
// Etapas: a) Construcción automática (Gradle)
//         b) Pruebas unitarias (JUnit 5 + Mockito + JaCoCo)
//         c) Análisis estático (SonarQube)
//         d) Pruebas funcionales (Selenium + Docker Compose)
// Se dispara con cada push al repositorio (webhook de GitHub).

pipeline {
    agent any

    triggers {
        githubPush()               // webhook de GitHub
        pollSCM('H/5 * * * *')     // respaldo si el webhook no llega
    }

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '15'))
        timeout(time: 30, unit: 'MINUTES')
        disableConcurrentBuilds()
    }

    environment {
        GRADLE_OPTS = '-Dorg.gradle.daemon=false'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                sh 'chmod +x gradlew'
            }
        }

        // a) Construcción automática: dependencias + compilación + empaquetado
        stage('Construcción (Gradle)') {
            steps {
                sh './gradlew --version'
                sh './gradlew clean compileJava compileTestJava'
                sh './gradlew bootJar jar -x test'
            }
            post {
                success {
                    archiveArtifacts artifacts: 'build/libs/*.jar, src/*/build/libs/*.jar', fingerprint: true
                }
            }
        }

        // b) Pruebas unitarias (se ejecutan antes de Sonar para enviarle la cobertura)
        stage('Pruebas Unitarias (JUnit)') {
            steps {
                sh './gradlew unitTest jacocoUnitTestReport'
            }
            post {
                always {
                    junit testResults: '**/build/test-results/unitTest/*.xml', allowEmptyResults: false
                    jacoco execPattern: '**/build/jacoco/unitTest.exec',
                           classPattern: '**/build/classes/java/main',
                           sourcePattern: 'src/*/main, apps/main'
                }
            }
        }

        // c) Análisis estático de código fuente
        stage('Análisis Estático (SonarQube)') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh './gradlew sonar -x test'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: false
                }
            }
        }

        // d) Pruebas funcionales automatizadas en entorno aislado con Docker Compose
        stage('Pruebas Funcionales (Selenium)') {
            steps {
                script {
                    try {
                        sh 'docker compose -p ci-test -f ci/docker-compose.test.yml up -d --build --wait'
                        sh 'SELENIUM_REMOTE_URL=http://host.docker.internal:4444/wd/hub APP_URL=http://app:8030 mvn -f selenium-tests/pom.xml test -Dtest=StudentsRegistrationSeleniumTest'
                    } finally {
                        sh 'docker compose -p ci-test -f ci/docker-compose.test.yml down -v || true'
                    }
                }
            }
            post {
                always {
                    junit testResults: 'selenium-tests/target/surefire-reports/*.xml', allowEmptyResults: true
                }
            }
        }
    }

    post {
        success { echo 'Pipeline OK' }
        failure { echo 'Pipeline FALLÓ – revisar la etapa con error' }
    }
}
