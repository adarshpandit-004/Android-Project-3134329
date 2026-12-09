
package ie.example.spendmap.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun CategorySpendingChart(
    categoryTotals: List<CategoryTotal>,
    modifier: Modifier = Modifier
) {
    // Add up the spending across all categories.
    val grandTotal = categoryTotals.sumOf { it.total }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Spending by category",
                style = MaterialTheme.typography.titleLarge
            )

            if (categoryTotals.isEmpty() || grandTotal <= 0.0) {
                Text(
                    text = "No category spending to show yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                categoryTotals.forEach { categoryTotal ->

                    // Calculate what proportion of total spending
                    // belongs to this category.
                    val proportion =
                        (categoryTotal.total / grandTotal).toFloat()

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = categoryTotal.category,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "€%.2f",
                                    categoryTotal.total
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        // Draw the full-width background bar and then
                        // draw a second bar showing this category's share.
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                        ) {
                            val barHeight = size.height
                            val cornerRadius = barHeight / 2f

                            drawRoundRect(
                                color = Color.LightGray.copy(alpha = 0.35f),
                                size = size,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    cornerRadius
                                )
                            )

                            drawRoundRect(
                                color = MaterialTheme.colorScheme.primary,
                                size = size.copy(
                                    width = size.width * proportion
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    cornerRadius
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
