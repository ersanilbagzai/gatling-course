// Runs when Jenkins starts: creates the job "perf-gate" from the Jenkinsfile in the course folder
import jenkins.model.Jenkins
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition
import org.jenkinsci.plugins.workflow.job.WorkflowJob

def jenkins = Jenkins.get()
def job = jenkins.getItem('perf-gate') ?: jenkins.createProject(WorkflowJob, 'perf-gate')
job.definition = new CpsFlowDefinition(new File('/course/jenkins/Jenkinsfile').text, true)
job.save()
