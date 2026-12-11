package com.aglakadam.app.feature.police

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.ui.components.ServiceCategoryCard

@Composable
fun PoliceScreen(
    strings: AppStrings,
    onSelect: (ServiceDestination) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ServiceCategoryCard(
            title = strings.policeLostItem,
            subtitle = strings.policeLostItemSub,
            icon = Icons.Outlined.Search,
            onClick = { onSelect(ServiceDestination.POLICE_LOST_ITEM) }
        )
        ServiceCategoryCard(
            title = strings.policeComplaint,
            subtitle = strings.policeComplaintSub,
            icon = Icons.Outlined.EditNote,
            onClick = { onSelect(ServiceDestination.POLICE_WRITTEN_COMPLAINT) }
        )
    }
}
