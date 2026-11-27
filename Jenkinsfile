// Pipeline CI/CD – Proyecto Final Ingeniería de Software II
// Etapas: a) Construcción automática (Gradle)
//         b) Análisis estático (SonarQube)
//         c) Pruebas unitarias (JUnit 5 + Mockito + JaCoCo)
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

        // c) Pruebas unitarias (se ejecutan antes de Sonar para enviarle la cobertura)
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

        // b) Análisis estático de código fuente
        stage('Análisis Estático (SonarQube)') {
            steps {
                // 'SonarQube' = nombre del servidor en Manage Jenkins > System > SonarQube servers
                withSonarQubeEnv('SonarQube') {
                    sh './gradlew sonar -x test'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    // Requiere el webhook de SonarQube -> http://jenkins:8080/sonarqube-webhook/
                    waitForQualityGate abortPipeline: false
                }
            }
        }
    }

    post {
        success { echo 'Pipeline OK' }
        failure { echo 'Pipeline FALLÓ – revisar la etapa con error' }
    }
}
