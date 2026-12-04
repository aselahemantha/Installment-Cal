package com.r2ops.tranche.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.r2ops.tranche.R

@Composable
fun PulseLogo(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Image(
        painter = painterResource(id = R.drawable.ic_launcher_art),
        contentDescription = stringResource(R.string.cd_tranche_icon),
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
