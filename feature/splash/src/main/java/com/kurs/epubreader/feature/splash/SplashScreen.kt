package com.kurs.epubreader.feature.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kurs.epubreader.core.resources.R as CoreR

@Composable
fun SplashScreen(
    viewModel: SplashViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
) {
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    SplashContent(isLoading = isLoading, modifier = modifier)
}

@Composable
private fun SplashContent(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = CoreR.drawable.ic_book),
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                tint = colors.primary,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = CoreR.string.splash_app_title),
                color = colors.onBackground,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(20.dp))
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colors.primary,
                    strokeWidth = 2.dp
                )
            }
        }
    }
}

@Preview
@Composable
private fun previewSplash(){
    MaterialTheme {
        SplashContent(true)
    }
}
