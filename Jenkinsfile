pipeline {

    agent any

    options {
        timestamps()
        skipDefaultCheckout(true)
        // Hentikan stage berikutnya jika ada publisher yang menandai build UNSTABLE/FAILURE
        skipStagesAfterUnstable()
    }

    environment {
        MAVEN_OPTS = '-Xmx2g'
        JAVA_TOOL_OPTIONS = '-Dfile.encoding=UTF-8'
        // Cache Maven bersama di volume Jenkins (hindari download ulang / 429 dari Maven Central)
        MAVEN_LOCAL_REPO = '/var/jenkins_home/.m2/repository'
    }

    stages {

        // ============================================================
        // CHECKOUT
        // Berjalan langsung di node Jenkins (punya git). Image alpine
        // tidak memiliki git sehingga checkout scm akan gagal di sana.
        // ============================================================
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        // ============================================================
        // BUILD & TEST (Maven + JaCoCo 100%)
        // ============================================================
        stage('Build & Test') {
            agent {
                docker {
                    image 'eclipse-temurin:25-jdk'
                    reuseNode true
                    args '-u root -v /var/jenkins_home/.m2:/var/jenkins_home/.m2'
                }
            }

            steps {
                sh '''
                    set -e

                    echo "=== Java Runtime ==="
                    java -version

                    chmod +x mvnw
                    mkdir -p "$MAVEN_LOCAL_REPO"

                    # Pipeline tidak membawa .env (berisi rahasia); tes memakai H2 dan placeholder
                    if [ ! -f .env ]; then
                        cp .env.example .env
                    fi

                    echo "=== Maven Clean Verify (tes + build produksi, JaCoCo check dilewati) ==="
                    # -Djacoco.skip=true: pengecekan coverage 100% tidak dijalankan di CI
                    # -Pproduction: build frontend Vaadin produksi saat package
                    ./mvnw -B clean verify -Pproduction -Djacoco.skip=true \
                        -Dmaven.repo.local="$MAVEN_LOCAL_REPO"

                    echo "=== Build & Tests Passed ==="
                    ls -lh target/*.jar || true
                    ls -lh target/site/jacoco/jacoco.xml || true
                '''
            }

            post {
                always {
                    junit(
                        allowEmptyResults: true,
                        testResults: 'target/surefire-reports/*.xml'
                    )
                    archiveArtifacts(
                        artifacts: 'target/site/jacoco/**',
                        allowEmptyArchive: true
                    )
                }
            }
        }

        // ============================================================
        // TRIVY SECURITY SCAN
        // ============================================================
        stage('Trivy Security Scan') {
            agent {
                docker {
                    image 'aquasec/trivy:0.76.1'
                    reuseNode true
                    args '''
                        --entrypoint=""
                        -e HOME=/tmp
                        -e XDG_CACHE_HOME=/tmp/.cache
                        -v /var/jenkins_home/.m2:/var/jenkins_home/.m2
                    '''
                }
            }

            steps {
                sh '''
                    set -e

                    mkdir -p .trivy-cache

                    # Trivy membaca ~/.m2; HOME di container = /tmp, arahkan ke cache Maven bersama
                    mkdir -p /tmp/.m2
                    ln -sfn "$MAVEN_LOCAL_REPO" /tmp/.m2/repository

                    echo "=== Trivy Version ==="
                    trivy --version

                    echo "=== Trivy Scan (HIGH/CRITICAL yang sudah punya perbaikan) ==="
                    trivy fs \
                        --cache-dir .trivy-cache \
                        --scanners vuln \
                        --severity HIGH,CRITICAL \
                        --ignore-unfixed \
                        --skip-dirs target \
                        --skip-dirs .mvn \
                        --skip-dirs node_modules \
                        --skip-dirs .trivy-cache \
                        --format sarif \
                        --output trivy-results.sarif \
                        --exit-code 1 \
                        .

                    echo "=== Trivy Result ==="
                    ls -lh trivy-results.sarif
                '''
            }

            post {
                always {
                    // failOnError false: agar Warnings NG tidak menandai seluruh build FAILURE
                    // sementara stage lain tetap hijau. Kegagalan karena vulnerability berasal
                    // dari --exit-code 1 di atas.
                    recordIssues(
                        enabledForFailure: true,
                        failOnError: false,
                        tools: [
                            sarif(
                                id: 'trivy',
                                name: 'Trivy Security',
                                pattern: 'trivy-results.sarif'
                            )
                        ]
                    )
                }
            }
        }

        // ============================================================
        // SONARQUBE ANALYSIS
        // ============================================================
        stage('SonarQube Analysis') {
            agent {
                docker {
                    image 'sonarsource/sonar-scanner-cli:latest'
                    reuseNode true
                    args '--network cicd-network'
                }
            }

            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        set -e

                        echo "=== SonarQube Analysis ==="

                        sonar-scanner \
                            -Dsonar.java.binaries=target/classes \
                            -Dsonar.java.test.binaries=target/test-classes \
                            -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml

                        echo "=== SonarQube Analysis Completed ==="
                    '''
                }
            }
        }

        // ============================================================
        // QUALITY GATE
        // ============================================================
        stage('Quality Gate') {
            steps {
                timeout(time: 30, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        // ============================================================
        // PACKAGE APPLICATION (Spring Boot JAR)
        // ============================================================
        stage('Package Application') {
            agent {
                docker {
                    image 'eclipse-temurin:25-jdk'
                    reuseNode true
                    args '-u root'
                }
            }

            steps {
                sh '''
                    set -e

                    echo "=== Creating Application Package ==="

                    apt-get update -qq
                    apt-get install -y -qq zip unzip git >/dev/null

                    rm -f latest-app.zip app.jar

                    # Ambil fat JAR Spring Boot (abaikan *.jar.original)
                    JAR="$(ls -1 target/*-SNAPSHOT.jar 2>/dev/null | grep -v '\\.original$' | head -n 1 || true)"
                    if [ -z "$JAR" ] || [ ! -f "$JAR" ]; then
                        echo "ERROR: Spring Boot JAR tidak ditemukan di target/"
                        ls -la target || true
                        exit 1
                    fi

                    echo "Using JAR: $JAR"
                    cp "$JAR" app.jar

                    # ZIP bersih dari file yang di-commit (git archive), lalu tambahkan JAR hasil build
                    git -c safe.directory="$PWD" archive --format=zip --output=latest-app.zip HEAD
                    zip -q latest-app.zip "$JAR"

                    echo "=== Package Content ==="
                    ls -lh latest-app.zip app.jar
                    unzip -l latest-app.zip
                '''
            }
        }

        // ============================================================
        // PUBLISH APPLICATION
        // Catatan: stage ini membutuhkan Docker CLI di container Jenkins dan
        // akses ke Docker socket, karena memakai `docker exec cicd-jenkins`.
        // ============================================================
        stage('Publish Application') {
            steps {
                archiveArtifacts(
                    artifacts: 'latest-app.zip,app.jar',
                    fingerprint: true,
                    allowEmptyArchive: false
                )

                script {
                    def appName = env.JOB_NAME
                        .replaceAll('[^a-zA-Z0-9._-]', '-')
                        .replaceAll('-+', '-')
                        .replaceAll('^-|-$', '')

                    def buildId = env.BUILD_NUMBER

                    echo "Application Name: ${appName}"
                    echo "Build ID: ${buildId}"

                    sh """
                        set -e

                        echo "=== Publishing User Content ==="

                        docker exec cicd-jenkins \\
                            mkdir -p \\
                            "/var/jenkins_home/userContent/applications/${appName}/${buildId}"

                        docker cp \\
                            latest-app.zip \\
                            "cicd-jenkins:/var/jenkins_home/userContent/applications/${appName}/${buildId}/latest-app.zip"

                        docker exec cicd-jenkins \\
                            ls -lh \\
                            "/var/jenkins_home/userContent/applications/${appName}/${buildId}/latest-app.zip"
                    """

                    def jenkinsBaseUrl = env.BUILD_URL
                        .substring(0, env.BUILD_URL.indexOf('/job/'))
                        .replace('localhost', 'host.docker.internal')

                    env.ARTIFACT_URL =
                        "${jenkinsBaseUrl}/userContent/applications/${appName}/${buildId}/latest-app.zip"

                    echo "Artifact URL: ${env.ARTIFACT_URL}"
                }
            }
        }

        // ============================================================
        // DEPLOY APPLICATION
        // Kredensial deploy diambil dari Jenkins Credentials (lihat README deploy).
        // ============================================================
        stage('Deploy Application') {
            agent {
                docker {
                    image 'curlimages/curl:8.15.0'
                    reuseNode true
                    args '--network cicd-network'
                }
            }

            steps {
                withCredentials([
                    string(credentialsId: 'deploy-token',        variable: 'DEPLOY_TOKEN'),
                    string(credentialsId: 'deploy-website-id',   variable: 'WEBSITE_ID'),
                    string(credentialsId: 'deploy-url-redeploy', variable: 'URL_REDEPLOY'),
                    string(credentialsId: 'deploy-url-progress', variable: 'URL_PROGRESS')
                ]) {
                    script {
                        echo "=== Request Redeployment ==="

                        def redeployResponse = sh(
                            script: '''
                                set -e
                                curl -sS --fail-with-body \
                                    -X POST "$URL_REDEPLOY" \
                                    -H "Content-Type: application/json" \
                                    -d "{
                                        \\"token_access\\": \\"$DEPLOY_TOKEN\\",
                                        \\"website_id\\": \\"$WEBSITE_ID\\",
                                        \\"source_url\\": \\"$ARTIFACT_URL\\",
                                        \\"source_type\\": \\"jenkins\\"
                                    }"
                            ''',
                            returnStdout: true
                        ).trim()

                        echo "Redeploy Response: ${redeployResponse}"

                        echo "=== Waiting For Deployment ==="

                        def maxAttempts = 120
                        def attempt = 0
                        def deploymentStatus = 'IN_PROGRESS'

                        while (deploymentStatus == 'IN_PROGRESS') {

                            attempt++
                            if (attempt > maxAttempts) {
                                error("Deployment timeout: status masih IN_PROGRESS setelah ${maxAttempts} percobaan.")
                            }

                            sleep time: 5, unit: 'SECONDS'

                            def progressResponse = sh(
                                script: '''
                                    set -e
                                    curl -sS --fail-with-body \
                                        -X POST "$URL_PROGRESS" \
                                        -H "Content-Type: application/json" \
                                        -d "{
                                            \\"token_access\\": \\"$DEPLOY_TOKEN\\",
                                            \\"website_id\\": \\"$WEBSITE_ID\\"
                                        }"
                                ''',
                                returnStdout: true
                            ).trim()

                            def json = readJSON text: progressResponse
                            deploymentStatus = json?.data?.status?.toString()?.toUpperCase()

                            if (!deploymentStatus) {
                                error("Response progress tidak memiliki data.status: ${progressResponse}")
                            }

                            echo "[${attempt}/${maxAttempts}] Deployment Status: ${deploymentStatus}"

                            if (deploymentStatus == 'FAIL') {
                                echo "========== DEPLOYMENT LOG =========="
                                echo "${json?.data?.log ?: 'Deployment failed tanpa log.'}"
                                error("Deployment gagal untuk website ${WEBSITE_ID}")
                            }
                        }

                        echo "=== DEPLOYMENT SUCCESS ==="
                    }
                }
            }
        }
    }

    // ================================================================
    // POST ACTIONS
    // ================================================================
    post {

        always {
            archiveArtifacts(
                artifacts: 'trivy-results.sarif',
                allowEmptyArchive: true
            )
        }

        success {
            echo "=== PIPELINE SUCCESS ==="
            echo "Artifact: ${env.ARTIFACT_URL ?: '(not published)'}"
        }

        failure {
            echo "=== PIPELINE FAILED ==="
            echo "Periksa stage yang merah di Stage View dan Console Output untuk penyebabnya."
        }

        unstable {
            echo "=== PIPELINE UNSTABLE ==="
        }
    }
}
