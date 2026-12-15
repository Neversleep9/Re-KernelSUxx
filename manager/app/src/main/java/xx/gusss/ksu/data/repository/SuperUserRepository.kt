package xx.gusss.ksu.data.repository

import xx.gusss.ksu.data.model.AppInfo
import xx.gusss.ksu.data.model.AppList

interface SuperUserRepository {
    suspend fun getAppList(): Result<AppList>
    suspend fun refreshProfiles(currentApps: List<AppInfo>): Result<List<AppInfo>>
}
