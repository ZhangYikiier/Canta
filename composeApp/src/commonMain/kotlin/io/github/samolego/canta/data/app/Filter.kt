package io.github.samolego.canta.data.app

/**
 * Filter for the app list.
 * @param name Name of the filter.
 * @param shouldShow Function to determine if the app should be shown.
 */
class Filter(
    val name: String,
    val shouldShow: (AppInfo) -> Boolean,
    val badgeInfo: AppBadgeInfo? = null
) {
    companion object {
        private fun capitalize(value: String): String =
            value.lowercase().replaceFirstChar { it.uppercase() }

        /** Filter to show all apps. */
        val any: Filter = Filter(name = "全部", shouldShow = { true })

        val user = Filter(name = "用户应用", shouldShow = { app -> !app.isSystemApp })

        /** List of available filters (restriction filters ordered cleanly: hidden -> disabled -> suspended). */
        val availableFilters: List<Filter>

        init {
            val removalFilters =
                AppBadgeInfo.entries.filter { AppBadgeInfo.SYSTEM != it }
                    .map { entry ->
                        Filter(
                            name = capitalize(entry.toString()),
                            shouldShow = { app -> app.badgeInfo == entry },
                            badgeInfo = entry
                        )
                    }.toMutableList()
            removalFilters.add(0, any)
            removalFilters.add(1, user)

            val unclassified =
                Filter(name = "未分类", shouldShow = { app -> app.badgeInfo == null })
            removalFilters.add(2, unclassified)

            // Strictly ordered by cleanliness: hidden -> disabled -> suspended.
            val hidden = Filter(name = "已隐藏", shouldShow = { app -> app.isHidden })
            val disabled = Filter(name = "已停用", shouldShow = { app -> app.isDisabled })
            val suspended = Filter(name = "已暂停", shouldShow = { app -> app.isSuspended })
            removalFilters.add(3, hidden)
            removalFilters.add(4, disabled)
            removalFilters.add(5, suspended)

            availableFilters = removalFilters
        }
    }
}
