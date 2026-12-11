package com.aglakadam.app.feature.car

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.ui.components.ServiceCategoryCard

@Composable
fun CarScreen(
    strings: AppStrings,
    onSelect: (ServiceDestination) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ServiceCategoryCard(
            title = strings.carLearnerLicense,
            subtitle = strings.carLearnerSub,
            icon = Icons.Outlined.Badge,
            onClick = { onSelect(ServiceDestination.CAR_LEARNER_LICENSE) }
        )
        ServiceCategoryCard(
            title = strings.carRenewal,
            subtitle = strings.carRenewalSub,
            icon = Icons.Outlined.Autorenew,
            onClick = { onSelect(ServiceDestination.CAR_DL_RENEWAL) }
        )
        ServiceCategoryCard(
            title = strings.carOwnership,
            subtitle = strings.carOwnershipSub,
            icon = Icons.Outlined.SwapHoriz,
            onClick = { onSelect(ServiceDestination.CAR_OWNERSHIP_TRANSFER) }
        )
    }
}
