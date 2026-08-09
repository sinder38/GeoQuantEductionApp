package com.example.geolearn.ui.game

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.geolearn.R
import com.example.geolearn.domain.model.Country

/** Test handle for the guess field, whose label text also appears inside the field itself */
const val GUESS_FIELD_TAG = "guess_field"

/** guess field, its suggestion list and the submit button */
@Composable
fun GuessInput(
    query: String,
    suggestions: List<Country>,
    notice: GuessNotice?,
    canGuess: Boolean,
    onQueryChange: (String) -> Unit,
    onSuggestionSelected: (Country) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(GUESS_FIELD_TAG),
            label = { Text(stringResource(R.string.game_guess_label)) },
            placeholder = { Text(stringResource(R.string.game_guess_placeholder)) },
            singleLine = true,
            isError = notice != null,
            supportingText = notice?.let { { Text(stringResource(it.messageRes)) } },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.game_cd_clear_query),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    keyboard?.hide()
                    onSubmit()
                },
            ),
        )

        if (suggestions.isNotEmpty()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                suggestions.forEachIndexed { position, country ->
                    if (position > 0) HorizontalDivider()
                    SuggestionRow(country, onClick = { onSuggestionSelected(country) })
                }
            }
        }

        Button(
            onClick = {
                keyboard?.hide()
                onSubmit()
            },
            enabled = canGuess,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.game_action_guess))
        }
    }
}

@Composable
private fun SuggestionRow(country: Country, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // emoji next to the name
        Text(text = country.flagEmoji, style = MaterialTheme.typography.titleMedium)
        Text(text = country.commonName, style = MaterialTheme.typography.bodyLarge)
    }
}

private val GuessNotice.messageRes: Int
    get() = when (this) {
        GuessNotice.NO_MATCH -> R.string.game_notice_no_match
        GuessNotice.ALREADY_GUESSED -> R.string.game_notice_already_guessed
    }
