package br.com.anoto.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val Esquema = lightColorScheme(
    primary = Cores.Texto,
    onPrimary = Cores.Fundo,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
    surface = Cores.Fundo,
    onSurface = Cores.Texto,
    surfaceContainerLow = Cores.Fundo,
    surfaceContainerHigh = Cores.Fundo,
    surfaceVariant = Cores.FundoSuave,
    onSurfaceVariant = Cores.TextoSuave,
    outline = Cores.BordaCampo,
    outlineVariant = Cores.Borda,
    error = Cores.Gastar,
    onError = Cores.Fundo
)

/** Cores fixas: não mudam com o papel de parede nem com o modo escuro (decisão 048). */
@Composable
fun AnotoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, typography = Letras, content = content)
}
