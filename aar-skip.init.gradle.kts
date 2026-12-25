gradle.beforeProject {
    tasks.configureEach {
        if (name.startsWith("check") && name.endsWith("AarMetadata")) {
            enabled = false
        }
    }
}
