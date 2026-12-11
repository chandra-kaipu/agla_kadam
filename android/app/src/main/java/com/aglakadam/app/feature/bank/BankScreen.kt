package com.aglakadam.app.feature.bank

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SyncAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.model.ServiceDestination
import com.aglakadam.app.core.ui.components.ServiceCategoryCard

@Composable
fun BankScreen(
    strings: AppStrings,
    onSelect: (ServiceDestination) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ServiceCategoryCard(
            title = strings.bankDeposit,
            subtitle = null,
            icon = Icons.Outlined.Savings,
            onClick = { onSelect(ServiceDestination.BANK_DEPOSIT) }
        )
        ServiceCategoryCard(
            title = strings.bankBorrow,
            subtitle = null,
            icon = Icons.Outlined.CurrencyRupee,
            onClick = { onSelect(ServiceDestination.BANK_BORROW) }
        )
        ServiceCategoryCard(
            title = strings.bankTransfer,
            subtitle = null,
            icon = Icons.Outlined.SyncAlt,
            onClick = { onSelect(ServiceDestination.BANK_TRANSFER) }
        )
        ServiceCategoryCard(
            title = strings.bankCamera,
            subtitle = null,
            icon = Icons.Outlined.PhotoCamera,
            onClick = { onSelect(ServiceDestination.BANK_CAMERA) }
        )
    }
}
