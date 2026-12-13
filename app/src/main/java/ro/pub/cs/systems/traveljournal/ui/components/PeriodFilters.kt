package ro.pub.cs.systems.traveljournal.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private val months = Month.values().map { it.getDisplayName(TextStyle.FULL, Locale.ENGLISH) }

@Composable
fun PeriodFilters(years: List<String>, datePrefix: String, onChange: (String) -> Unit) {
    val year = datePrefix.take(4)
    val month = datePrefix.drop(5).take(2).toIntOrNull()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilterMenu("All time", years, year, Modifier.weight(1f), onChange = onChange)
        FilterMenu(
            allLabel = "All months",
            options = months,
            selected = month?.let { months.getOrNull(it - 1) }.orEmpty(),
            modifier = Modifier.weight(1f),
            enabled = year.isNotEmpty(),
        ) { name ->
            val number = (months.indexOf(name) + 1).toString().padStart(2, '0')
            onChange(if (name.isEmpty()) year else "$year-$number")
        }
    }
}

@Composable
fun FilterMenu(
    allLabel: String,
    options: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = selected.ifEmpty { allLabel },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .width(maxWidth)
                .heightIn(max = 48.dp * 4 + 16.dp), // Four rows plus Material menu padding.
        ) {
            for (option in listOf("") + options) {
                DropdownMenuItem(
                    text = { Text(option.ifEmpty { allLabel }) },
                    onClick = {
                        expanded = false
                        onChange(option)
                    },
                )
            }
        }
    }
}
