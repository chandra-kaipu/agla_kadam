package com.aglakadam.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalPolice
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aglakadam.app.core.data.local.FormDraftEntity
import com.aglakadam.app.core.i18n.AppStrings
import com.aglakadam.app.core.ui.components.ServiceCategoryCard
import com.aglakadam.app.core.ui.components.ThinOutlinedButton
import com.aglakadam.app.core.ui.theme.LocalAglaKadamPalette

@Composable
fun HomeScreen(
    strings: AppStrings,
    latestDraft: FormDraftEntity?,
    onResumeDraft: (FormDraftEntity) -> Unit,
    onBank: () -> Unit,
    onCar: () -> Unit,
    onPolice: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val palette = LocalAglaKadamPalette.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = strings.homeTitle,
            color = palette.text,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )

        if (latestDraft != null) {
            ThinOutlinedButton(
                label = "${strings.resumeSavedScanButton}: ${latestDraft.formName}",
                icon = Icons.Outlined.History,
                onClick = { onResumeDraft(latestDraft) },
                modifier = Modifier.fillMaxWidth(),
                accentBorder = true,
                accentText = true
            )
        }

        ServiceCategoryCard(
            title = strings.bankLabel,
            subtitle = null,
            icon = Icons.Outlined.AccountBalance,
            onClick = onBank
        )

        ServiceCategoryCard(
            title = strings.carLabel,
            subtitle = null,
            icon = Icons.Outlined.DirectionsCar,
            onClick = onCar
        )

        ServiceCategoryCard(
            title = strings.policeStationLabel,
            subtitle = null,
            icon = Icons.Outlined.LocalPolice,
            onClick = onPolice
        )

        Spacer(modifier = Modifier.height(4.dp))

        ThinOutlinedButton(
            label = strings.mySavedProfileButton,
            icon = Icons.Outlined.PersonOutline,
            onClick = onOpenProfile,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
