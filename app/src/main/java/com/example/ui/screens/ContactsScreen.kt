package com.example.ui.screens

import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactItem
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.GraphiteBorder
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLinkColors
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverGrey
import com.example.ui.theme.SlateGrey

@Composable
fun ContactsScreen(
    contacts: List<ContactItem>,
    pinnedContacts: List<ContactItem>,
    searchQuery: String,
    hasContactsPermission: Boolean,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onTogglePin: (ContactItem) -> Unit,
    onCallContact: (ContactItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val linkColors = LocalLinkColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 20.dp),
        ) {
            // Search & Add Contact Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("contacts_search_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.contacts_search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateGrey,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = linkColors.accent,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_contacts_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = SilverGrey,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CarbonPanel,
                        unfocusedContainerColor = CarbonPanel,
                        focusedBorderColor = linkColors.accent,
                        unfocusedBorderColor = GraphiteBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        cursorColor = linkColors.accent,
                    ),
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, GraphiteBorder),
                ) {
                    IconButton(
                        onClick = {
                            val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                                type = ContactsContract.RawContacts.CONTENT_TYPE
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(52.dp)
                            .testTag("add_new_contact_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = stringResource(R.string.action_add_contact),
                            tint = linkColors.accent,
                        )
                    }
                }
            }

            if (!hasContactsPermission) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, linkColors.accentBorderGlow),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contacts,
                            contentDescription = null,
                            tint = linkColors.accent,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.contacts_permission_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.contacts_permission_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SilverGrey,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRequestContactsPermission,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = linkColors.accent,
                                contentColor = linkColors.onAccent,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("grant_contacts_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.contacts_permission_grant),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            if (pinnedContacts.isNotEmpty() && searchQuery.isBlank()) {
                Text(
                    text = stringResource(R.string.favorites_header),
                    style = MaterialTheme.typography.labelMedium,
                    color = linkColors.accent,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(pinnedContacts, key = { it.normalizedNumber }) { contact ->
                        PinnedContactChip(
                            contact = contact,
                            onCall = { onCallContact(contact) },
                        )
                    }
                }
            }

            if (hasContactsPermission) {
                Text(
                    text = "${stringResource(R.string.all_contacts_header)} (${contacts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = SlateGrey,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = linkColors.accent)
                    }
                }

                hasContactsPermission && contacts.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Contacts,
                                contentDescription = null,
                                tint = SlateGrey,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.contacts_empty),
                                style = MaterialTheme.typography.titleMedium,
                                color = SilverGrey,
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(contacts, key = { it.id }) { contact ->
                            ContactRowCard(
                                contact = contact,
                                onTogglePin = { onTogglePin(contact) },
                                onCall = { onCallContact(contact) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinnedContactChip(
    contact: ContactItem,
    onCall: () -> Unit,
) {
    val linkColors = LocalLinkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = linkColors.accentContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, linkColors.accentBorderGlow),
        modifier = Modifier
            .clickable(onClick = onCall)
            .testTag("pinned_contact_${contact.normalizedNumber}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = linkColors.accent,
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = contact.name.firstOrNull()?.uppercase() ?: "#",
                        style = MaterialTheme.typography.labelLarge,
                        color = linkColors.onAccent,
                    )
                }
            }
            Column {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = contact.phoneNumber,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = linkColors.accent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ContactRowCard(
    contact: ContactItem,
    onTogglePin: () -> Unit,
    onCall: () -> Unit,
) {
    val linkColors = LocalLinkColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, GraphiteBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCall)
            .testTag("contact_card_${contact.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = ElevatedCarbon,
                border = BorderStroke(1.dp, if (contact.isPinned) linkColors.accent else GraphiteBorder),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = contact.name.firstOrNull()?.uppercase() ?: "#",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (contact.isPinned) linkColors.accent else PureWhite,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${contact.phoneNumber} • ${contact.label}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = SilverGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pin_contact_${contact.id}"),
            ) {
                Icon(
                    imageVector = if (contact.isPinned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = if (contact.isPinned) "Unpin contact" else "Pin contact",
                    tint = if (contact.isPinned) linkColors.accent else SlateGrey,
                )
            }

            Surface(
                shape = CircleShape,
                color = linkColors.accentContainer,
                border = BorderStroke(1.dp, linkColors.accent.copy(alpha = 0.7f)),
            ) {
                IconButton(
                    onClick = onCall,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .testTag("call_contact_${contact.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call ${contact.name}",
                        tint = linkColors.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
