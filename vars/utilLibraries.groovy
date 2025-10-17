import java.text.SimpleDateFormat
import java.util.*

/**
 * Jenkins Pipeline Shared Library
 * 通用工具函数集合
 */

// 判断git代码是否有更新, 没更新则终止流水线
@NonCPS
def getChangeString() {
    def MAX_MSG_LEN = 100
    def changeString = ""
    echo "Gathering SCM changes"

    def changeLogSets = currentBuild.changeSets
    for (int i = 0; i < changeLogSets.size(); i++) {
        def entries = changeLogSets[i].items
        for (int j = 0; j < entries.length; j++) {
            def entry = entries[j]
            def truncatedMsg = entry.msg.take(MAX_MSG_LEN)
            changeString += " - [${entry.commitId}] [${entry.author}] ${truncatedMsg}\n"
        }
    }

    if (!changeString) {
        currentBuild.result = 'ABORTED'
        error '无代码更新，流水线终止'
    }
    return changeString
}

/**
 * 构建 SSH 远程主机配置
 * @param sshCredentialsId Jenkins 凭据ID（username+password类型）
 * @param ip 目标主机 IP
 * @param port SSH 端口，默认22
 * @return Map 远程连接对象
 */
def getRemoteServer(String sshCredentialsId, String ip, Integer port = 22) {
    def remote = [
        name: 'root',
        host: ip,
        port: port ?: 22,
        allowAnyHosts: true
    ]

    withCredentials([usernamePassword(
        credentialsId: sshCredentialsId,
        passwordVariable: 'PASSWORD',
        usernameVariable: 'USERNAME'
    )]) {
        remote.user = USERNAME
        remote.password = PASSWORD
    }

    return remote
}

/**
 * 返回当前流水线构建信息
 * @return List 含构建项目信息
 */
def createBuildInfo() {
    return [
        currentBuild.fullProjectName,
        currentBuild.fullDisplayName,
        currentBuild.currentResult,
        currentBuild.durationString,
        currentBuild.getBuildCauses()[0]?.shortDescription ?: "Unknown",
        currentBuild.number
    ]
}

/**
 * 获取当前时间（小时+分钟）
 * @return String 例如 "1420"
 */
def getTimeByHourMin() {
    def dt = new Date()
    def sdf = new SimpleDateFormat("HHmm")
    def rightNow = Calendar.getInstance()
    rightNow.setTime(dt)
    def dt1 = rightNow.getTime()
    return sdf.format(dt1)
}

/**
 * 读取项目中的pom.xml文件，提取版本号
 * @return String 版本号，如 "1.0.3"
 */
def getPomVersion() {
    def text = readFile('pom.xml')
    def matcher = text =~ /<version>([^<]+)<\/version>/
    // 只取第一个 <version>，避免父POM或依赖干扰
    return matcher ? matcher[0][1].trim() : null
}

