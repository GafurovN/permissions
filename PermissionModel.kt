class PermissionModel {
    private var denials = 0

    var granted = false
        private set

    val rationale: Boolean get() = !granted && denials == 1
    val dialogShows: Boolean get() = !granted && denials < 2

    fun request(userAllows: Boolean) {
        if (!dialogShows) return
        if (userAllows) {
            granted = true
        } else {
            denials++
        }
    }
}

fun main() {
    val permission = PermissionModel()
    val requests = listOf(
        "Deny" to false,
        "Deny again" to false,
        "Request again" to false,
        "Try to allow" to true
    )
    for ((action, allows) in requests) {
        val dialogAppeared = permission.dialogShows
        permission.request(allows)
        val result = if (dialogAppeared) "" else " (no dialog, denied immediately)"
        println(
            "$action$result: granted=${permission.granted}, " +
                "rationale=${permission.rationale}, dialogShows=${permission.dialogShows}"
        )
    }
}
