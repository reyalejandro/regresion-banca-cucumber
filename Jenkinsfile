// Mismo flujo que GitHub Actions, en Jenkins: entorno descartable con docker compose, credenciales desde
// el almacén de Jenkins (nunca en el repo), reporte archivado y, si se pide, ejecución cargada en Xray Cloud.
pipeline {
  agent any

  parameters {
    string(name: 'TAGS', defaultValue: '@regression', description: 'Tags separados por coma (ej.: @smoke,@api)')
    booleanParam(name: 'SUBIR_A_XRAY', defaultValue: false, description: 'Cargar la ejecución en Jira Xray Cloud')
  }

  options {
    timeout(time: 30, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '20'))
    disableConcurrentBuilds()
  }

  environment {
    COMPOSE_PROJECT_NAME = "regresion-${env.BUILD_NUMBER}"
  }

  stages {
    stage('Pruebas') {
      steps {
        // Una prueba en rojo marca el build como fallido pero no saltea Xray: la ejecución con fallas también se carga.
        catchError(buildResult: 'FAILURE', stageResult: 'FAILURE') {
          withCredentials([usernamePassword(credentialsId: 'banco-usuario-prueba',
                                            usernameVariable: 'BANCO_USUARIO', passwordVariable: 'BANCO_CLAVE')]) {
            sh 'TAGS="$TAGS" docker compose up --build --abort-on-container-exit --exit-code-from pruebas'
          }
        }
      }
    }

    stage('Xray') {
      // Necesita jq en el agente. El reporte queda dentro del contenedor (no hay volumen): se copia antes de subirlo.
      when { expression { params.SUBIR_A_XRAY } }
      steps {
        sh 'mkdir -p results && docker compose cp pruebas:/home/qa/app/results/. results/'
        withCredentials([usernamePassword(credentialsId: 'xray-api', usernameVariable: 'XRAY_CLIENT_ID', passwordVariable: 'XRAY_CLIENT_SECRET'),
                         string(credentialsId: 'jira-basic', variable: 'JIRA_BASIC'),
                         string(credentialsId: 'jira-sitio', variable: 'JIRA_SITIO')]) {
          sh 'bash scripts/subir-a-xray.sh'
        }
      }
    }
  }

  post {
    always {
      sh 'mkdir -p results && docker compose cp pruebas:/home/qa/app/results/. results/ || true'
      junit allowEmptyResults: true, testResults: 'results/cucumber.xml'
      archiveArtifacts artifacts: 'results/**', allowEmptyArchive: true
      sh 'docker compose down -v || true'
    }
  }
}
