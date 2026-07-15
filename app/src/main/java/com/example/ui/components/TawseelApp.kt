package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ChatMessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.MenuItem
import com.example.ui.viewmodel.TawseelViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TawseelApp(
    viewModel: TawseelViewModel,
    modifier: Modifier = Modifier
) {
    val currentRole by viewModel.currentRole.collectAsState()
    val customerScreen by viewModel.customerScreen.collectAsState()
    val restaurantScreen by viewModel.restaurantScreen.collectAsState()
    val driverScreen by viewModel.driverScreen.collectAsState()
    val selectedOrderId by viewModel.selectedOrderId.collectAsState()
    val orders by viewModel.allOrders.collectAsState()

    val customerNotifs by viewModel.customerNotifications.collectAsState()
    val restaurantNotifs by viewModel.restaurantNotifications.collectAsState()
    val driverNotifs by viewModel.driverNotifications.collectAsState()

    val unreadCustomer = customerNotifs.count { !it.isRead }
    val unreadRestaurant = restaurantNotifs.count { !it.isRead }
    val unreadDriver = driverNotifs.count { !it.isRead }

    // Enforce RTL Layout Direction for seamless Arabic presentation
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .statusBarsPadding()
                ) {
                    // Header App Brand
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(BentoPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsBike,
                                    contentDescription = "Logo",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "توصيل هب",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Status notification bell
                        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = "Alerts",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            val currentUnread = when (currentRole) {
                                "CUSTOMER" -> unreadCustomer
                                "RESTAURANT" -> unreadRestaurant
                                else -> unreadDriver
                            }
                            if (currentUnread > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color.Red),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = currentUnread.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Role / perspective selector tab row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        RoleTabItem(
                            title = "العميل 🧑",
                            isActive = currentRole == "CUSTOMER",
                            badgeCount = unreadCustomer,
                            onClick = { viewModel.setRole("CUSTOMER") },
                            modifier = Modifier.weight(1f).testTag("customer_role_tab")
                        )
                        RoleTabItem(
                            title = "المطعم 👨‍🍳",
                            isActive = currentRole == "RESTAURANT",
                            badgeCount = unreadRestaurant,
                            onClick = { viewModel.setRole("RESTAURANT") },
                            modifier = Modifier.weight(1f).testTag("restaurant_role_tab")
                        )
                        RoleTabItem(
                            title = "السائق 🚴",
                            isActive = currentRole == "DRIVER",
                            badgeCount = unreadDriver,
                            onClick = { viewModel.setRole("DRIVER") },
                            modifier = Modifier.weight(1f).testTag("driver_role_tab")
                        )
                    }
                }
            },
            bottomBar = {
                // Persistent Contextual Navigation depending on selected role
                Surface(
                    tonalElevation = 8.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    when (currentRole) {
                        "CUSTOMER" -> {
                            NavigationBar {
                                NavigationBarItem(
                                    icon = { Icon(Icons.Filled.Restaurant, "Menu") },
                                    label = { Text("القائمة") },
                                    selected = customerScreen == "HOME",
                                    onClick = { viewModel.setCustomerScreen("HOME") },
                                    modifier = Modifier.testTag("nav_menu")
                                )
                                NavigationBarItem(
                                    icon = {
                                        BadgedBox(badge = {
                                            val cartCount = viewModel.cart.collectAsState().value.values.sum()
                                            if (cartCount > 0) {
                                                Badge { Text(cartCount.toString()) }
                                            }
                                        }) {
                                            Icon(Icons.Filled.ShoppingCart, "Cart")
                                        }
                                    },
                                    label = { Text("السلة") },
                                    selected = customerScreen == "CART",
                                    onClick = { viewModel.setCustomerScreen("CART") },
                                    modifier = Modifier.testTag("nav_cart")
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Filled.DirectionsBike, "Tracking") },
                                    label = { Text("تتبع الطلب") },
                                    selected = customerScreen == "TRACKING",
                                    onClick = { viewModel.setCustomerScreen("TRACKING") },
                                    modifier = Modifier.testTag("nav_tracking")
                                )
                            }
                        }
                        "RESTAURANT" -> {
                            NavigationBar {
                                NavigationBarItem(
                                    icon = { Icon(Icons.Filled.ReceiptLong, "Orders") },
                                    label = { Text("الطلبات النشطة") },
                                    selected = restaurantScreen == "ORDERS",
                                    onClick = { viewModel.setRestaurantScreen("ORDERS") }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Filled.History, "History") },
                                    label = { Text("سجل المبيعات") },
                                    selected = restaurantScreen == "HISTORY",
                                    onClick = { viewModel.setRestaurantScreen("HISTORY") }
                                )
                            }
                        }
                        "DRIVER" -> {
                            NavigationBar {
                                NavigationBarItem(
                                    icon = { Icon(Icons.Filled.LocalShipping, "Jobs") },
                                    label = { Text("طلبات التوصيل") },
                                    selected = driverScreen == "AVAILABLE_JOBS",
                                    onClick = { viewModel.setDriverScreen("AVAILABLE_JOBS") }
                                )
                                NavigationBarItem(
                                    icon = { Icon(Icons.Filled.Map, "Active delivery") },
                                    label = { Text("التوصيل النشط") },
                                    selected = driverScreen == "MY_DELIVERY",
                                    onClick = { viewModel.setDriverScreen("MY_DELIVERY") }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Main dynamic content routers depending on active role
                AnimatedContent(
                    targetState = currentRole,
                    transitionSpec = {
                        slideInHorizontally { width -> if (targetState == "CUSTOMER") -width else width } + fadeIn() togetherWith
                                slideOutHorizontally { width -> if (targetState == "CUSTOMER") width else -width } + fadeOut()
                    },
                    label = "roleChange"
                ) { role ->
                    when (role) {
                        "CUSTOMER" -> CustomerWorkflow(viewModel)
                        "RESTAURANT" -> RestaurantWorkflow(viewModel)
                        "DRIVER" -> DriverWorkflow(viewModel)
                    }
                }

                // In-App Instant System Notification Banner Overlay (Simulated push popup!)
                val latestNotif = when (currentRole) {
                    "CUSTOMER" -> customerNotifs.firstOrNull()
                    "RESTAURANT" -> restaurantNotifs.firstOrNull()
                    else -> driverNotifs.firstOrNull()
                }

                if (latestNotif != null && latestNotif.timestamp > System.currentTimeMillis() - 4000) {
                    // Show a toast-like floating card for 4 seconds from creation
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + slideInVertically { -100 },
                        exit = fadeOut() + slideOutVertically { -100 },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp)
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(20.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BentoPrimary.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(BentoPrimary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = "Notification",
                                        tint = BentoPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = latestNotif.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = latestNotif.message,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RoleTabItem(
    title: String,
    isActive: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = spring(),
        label = "tabBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "tabText"
    )

    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center
            )
            if (badgeCount > 0) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color.White else Color.Red),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeCount.toString(),
                        color = if (isActive) BentoPrimary else Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ---------------- CUSTOMER PERSPECTIVE WORKFLOW ----------------

@Composable
fun CustomerWorkflow(viewModel: TawseelViewModel) {
    val screen by viewModel.customerScreen.collectAsState()

    AnimatedContent(targetState = screen, label = "customerSubWorkflow") { current ->
        when (current) {
            "HOME" -> CustomerHomeScreen(viewModel)
            "CART" -> CustomerCartScreen(viewModel)
            "TRACKING" -> CustomerTrackingScreen(viewModel)
        }
    }
}

@Composable
fun CustomerHomeScreen(viewModel: TawseelViewModel) {
    val cart by viewModel.cart.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Visual Banner (Saudi Feast promotion)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(BentoPrimary, BentoMapBackground)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "عروض الصيف الكبرى 🌴",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "توصيل مجاني لجميع المطاعم الشعبية!",
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.padding(2.dp)
                        ) {
                            Text(
                                text = "كود: TAWSEEL",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "قائمة الأطعمة الأكثر طلباً 🔥",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(viewModel.menuItems) { item ->
            val count = cart[item.name] ?: 0
            FoodMenuItemCard(
                item = item,
                quantity = count,
                onAdd = { viewModel.addToCart(item.name) },
                onRemove = { viewModel.removeFromCart(item.name) }
            )
        }
    }
}

@Composable
fun FoodMenuItemCard(
    item: MenuItem,
    quantity: Int,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderGray.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Emulated food visual block using a clean emoji gradient box
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(BentoPrimary.copy(alpha = 0.15f), Color.Transparent)
                        )
                    )
                    .border(1.dp, BorderGray.copy(alpha = 0.1f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                val emoji = item.name.split(" ").lastOrNull() ?: "🍔"
                Text(text = emoji, fontSize = 38.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name.substringBeforeLast(" "),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = item.description,
                    fontSize = 11.sp,
                    color = TextGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 14.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${item.price} ريال",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = BentoPrimary
                )
            }

            // Cart add/remove operations
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (quantity > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier
                                .size(32.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(Icons.Filled.Remove, "Remove", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = quantity.toString(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onAdd,
                            modifier = Modifier
                                .size(32.dp)
                                .background(BentoPrimary, CircleShape)
                        ) {
                            Icon(Icons.Filled.Add, "Add", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                } else {
                    Button(
                        onClick = onAdd,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("إضافة", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerCartScreen(viewModel: TawseelViewModel) {
    val cart by viewModel.cart.collectAsState()
    var deliveryAddress by remember { mutableStateOf("حي الياسمين، شارع أنس بن مالك، الرياض 📍") }

    if (cart.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Filled.RemoveShoppingCart,
                    contentDescription = "Empty",
                    tint = TextGray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "سلة التسوق فارغة حالياً",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "تصفح القائمة وأضف بعض الأكلات اللذيذة!",
                    fontSize = 13.sp,
                    color = TextGray
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.setCustomerScreen("HOME") },
                    colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("اكتشف الأطعمة")
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "تفاصيل الطلب 🛒",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // List items
            items(cart.entries.toList()) { entry ->
                val menuItem = viewModel.menuItems.find { it.name == entry.key }
                if (menuItem != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = entry.key.substringBeforeLast(" "),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${entry.value} × ${menuItem.price} ريال",
                                fontSize = 12.sp,
                                color = TextGray
                            )
                        }
                        Text(
                            text = "${entry.value * menuItem.price} ريال",
                            fontWeight = FontWeight.Bold,
                            color = BentoPrimary
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 0.5.dp)
                }
            }

            // Total calculations
            item {
                val subtotal = cart.entries.sumOf { entry ->
                    val item = viewModel.menuItems.find { it.name == entry.key }
                    (item?.price ?: 0.0) * entry.value
                }
                val deliveryFee = 15.0
                val total = subtotal + deliveryFee

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("قيمة الطلب:", color = TextGray)
                            Text("$subtotal ريال")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("رسوم التوصيل:", color = TextGray)
                            Text("$deliveryFee ريال")
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الإجمالي الكلي:", fontWeight = FontWeight.Bold)
                            Text("$total ريال", color = BentoPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                    }
                }
            }

            // Address Inputs
            item {
                Text(
                    text = "عنوان التوصيل 📍",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = deliveryAddress,
                    onValueChange = { deliveryAddress = it },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("أدخل عنوان الشارع أو الحي في الرياض") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                // Quick preset locations
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val presets = listOf("حي الملقا 🏘️", "حي السليمانية 🏙️", "حي الياسمين 🌴")
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = { deliveryAddress = "$preset، الرياض" },
                            label = { Text(preset, fontSize = 11.sp) }
                        )
                    }
                }
            }

            // Checkout action
            item {
                Button(
                    onClick = { viewModel.placeOrder(deliveryAddress) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("checkout_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary)
                ) {
                    Text("إرسال الطلب للمطعم 🚀", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun CustomerTrackingScreen(viewModel: TawseelViewModel) {
    val orders by viewModel.allOrders.collectAsState()
    val activeTrackingOrder by viewModel.currentTrackingOrder.collectAsState()

    // Find the latest active order or let user select one
    val currentActiveOrder = activeTrackingOrder ?: orders.firstOrNull()

    if (currentActiveOrder == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                Icon(
                    imageVector = Icons.Filled.DirectionsBike,
                    contentDescription = "No order",
                    tint = TextGray,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "لا توجد طلبات نشطة لتتبعها",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "قم بطلب وجبة لذيذة من القائمة أولاً لتتبع حالتها مباشرة.",
                    fontSize = 13.sp,
                    color = TextGray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { viewModel.setCustomerScreen("HOME") },
                    colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("اطلب الآن")
                }
            }
        }
    } else {
        // Active Tracking Screen!
        if (viewModel.selectedOrderId.collectAsState().value != currentActiveOrder.id) {
            viewModel.selectOrder(currentActiveOrder.id)
        }

        val etaMinutes = when (currentActiveOrder.status) {
            "PENDING" -> "15"
            "PREPARING" -> "12"
            "READY" -> "8"
            "PICKED_UP" -> "4"
            "DELIVERED" -> "0"
            else -> "10"
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Instant Notification Overlay (Simulated)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF21005D)),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pulseTransition = rememberInfiniteTransition(label = "pulse_notif")
                        val pulseAlpha by pulseTransition.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1000, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulse_notif"
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFB4AB).copy(alpha = pulseAlpha))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "تنبيه فوري: تم تحديث حالة طلبك إلى [${getStatusLabel(currentActiveOrder.status)}]",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE6E1E5)
                        )
                    }
                }
            }

            // Top Header Info Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "طلبك الحالي",
                            fontSize = 12.sp,
                            color = BentoPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تتبع التوصيل رقم #${currentActiveOrder.id} 📦",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = BentoTextDark
                        )
                    }

                    // Display nice status pill
                    val statusLabel = getStatusLabel(currentActiveOrder.status)
                    val statusColor = getStatusColor(currentActiveOrder.status)
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Live Custom GPS Map Canvas with Floating Status Bubble (Bento Card ColSpan 2, RowSpan 2)
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DeliveryMapCanvas(
                            driverLat = currentActiveOrder.driverLatitude,
                            driverLng = currentActiveOrder.driverLongitude,
                            status = currentActiveOrder.status,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Floating Status Bubble
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BentoPrimary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("📍", fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("الموقع الحالي للسايق", fontSize = 11.sp, color = BentoTextSub, fontWeight = FontWeight.Medium)
                                    Text(currentActiveOrder.deliveryAddress.substringBefore("،"), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BentoTextDark)
                                }
                            }
                        }
                    }
                }
            }

            // Restaurant & ETA Row (Parallel Bento Cards)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Restaurant Card (ColSpan 1)
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = BentoContainer),
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "المطعم",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoTertiary,
                                letterSpacing = 1.sp
                            )
                            Column {
                                Text(
                                    text = currentActiveOrder.restaurantName,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoTextDark,
                                    lineHeight = 22.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = getStatusLabel(currentActiveOrder.status),
                                    fontSize = 12.sp,
                                    color = BentoTextSub,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // ETA Card (ColSpan 1)
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = BentoContainerLight),
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp)
                            .border(1.dp, BorderGray.copy(alpha = 0.2f), RoundedCornerShape(28.dp)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = etaMinutes,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Black,
                                color = BentoPrimary,
                                lineHeight = 42.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "دقيقة متبقية",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = BentoTextSub
                            )
                        }
                    }
                }
            }

            // Driver Card (ColSpan 2)
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderGray, RoundedCornerShape(28.dp)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(BentoMapBackground, BentoPrimary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("🚴", fontSize = 28.sp)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = currentActiveOrder.driverName ?: "بانتظار قبول السائق...",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BentoTextDark
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (currentActiveOrder.driverName != null) "تويوتا كامري - ٥٥٣٢" else "سيتم التعيين فوراً",
                                    fontSize = 12.sp,
                                    color = BentoTextSub
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(BentoContainerLight)
                                    .clickable { /* dial */ },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("📞", fontSize = 16.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(BentoContainerLight)
                                    .clickable { /* chat focus */ },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("💬", fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            // Order Contents Summary Card (ColSpan 2)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("محتويات السلة:", fontSize = 12.sp, color = BentoTextSub)
                            Text(currentActiveOrder.itemsSummary, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BentoTextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("المبلغ الإجمالي المدفوع:", fontSize = 12.sp, color = BentoTextSub)
                            Text("${currentActiveOrder.totalPrice} ريال", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BentoPrimary)
                        }
                    }
                }
            }

            // Timeline status flow
            item {
                OrderTimeline(status = currentActiveOrder.status)
            }

            // Realtime Order Chat module
            item {
                Text(
                    text = "محادثة فورية مع أطراف الطلب 💬",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BentoTextDark,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                OrderChatModule(
                    orderId = currentActiveOrder.id,
                    viewModel = viewModel
                )
            }
        }
    }
}

// ---------------- RESTAURANT PERSPECTIVE WORKFLOW ----------------

@Composable
fun RestaurantWorkflow(viewModel: TawseelViewModel) {
    val screen by viewModel.restaurantScreen.collectAsState()
    val orders by viewModel.allOrders.collectAsState()

    val activeOrders = orders.filter { it.status != "DELIVERED" }
    val historyOrders = orders.filter { it.status == "DELIVERED" }

    if (screen == "ORDERS") {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "لوحة تحكم الطلبات النشطة 👨‍🍳",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (activeOrders.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = "None",
                                tint = TextGray,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لا توجد طلبات نشطة حالياً",
                                fontSize = 14.sp,
                                color = TextGray
                            )
                        }
                    }
                }
            } else {
                items(activeOrders) { order ->
                    RestaurantOrderCard(
                        order = order,
                        onAccept = { viewModel.acceptOrder(order.id) },
                        onReady = { viewModel.markOrderReady(order.id) },
                        onJoinChat = {
                            viewModel.selectOrder(order.id)
                            viewModel.setCustomerScreen("TRACKING") // Just in case, set tracking details
                        }
                    )
                }
            }
        }
    } else {
        // Sales History Screen
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "سجل المبيعات والطلبات المكتملة 📈",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val totalSales = historyOrders.sumOf { it.totalPrice }
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentGreen.copy(alpha = 0.1f)),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("إجمالي دخل المبيعات المكتملة", color = AccentGreen, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("$totalSales ريال", fontSize = 28.sp, fontWeight = FontWeight.Black, color = AccentGreen)
                        Text("مبني على ${historyOrders.size} طلبات تم توصيلها بنجاح للعملاء.", fontSize = 11.sp, color = TextGray)
                    }
                }
            }

            if (historyOrders.isEmpty()) {
                item {
                    Text("لا توجد مبيعات مسجلة حتى الآن.", color = TextGray, modifier = Modifier.padding(16.dp))
                }
            } else {
                items(historyOrders) { order ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("طلب رقم #${order.id}", fontWeight = FontWeight.Bold)
                                Text("العميل: ${order.customerName}", fontSize = 12.sp, color = TextGray)
                                Text(order.itemsSummary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("${order.totalPrice} ريال", color = AccentGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RestaurantOrderCard(
    order: OrderEntity,
    onAccept: () -> Unit,
    onReady: () -> Unit,
    onJoinChat: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "طلب جديد رقم #${order.id} 🍔",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "العميل: ${order.customerName}",
                        fontSize = 12.sp,
                        color = TextGray
                    )
                }

                // Status tag
                Surface(
                    color = getStatusColor(order.status).copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = getStatusLabel(order.status),
                        color = getStatusColor(order.status),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Cart details
            Text(
                text = "مكونات الوجبة:",
                fontSize = 12.sp,
                color = TextGray,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = order.itemsSummary,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("الموقع المطلوب:", fontSize = 12.sp, color = TextGray)
                Text(order.deliveryAddress, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("المبلغ الإجمالي المدفوع للعميل:", fontSize = 12.sp, color = TextGray)
                Text("${order.totalPrice} ريال", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BentoPrimary)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action triggers for restaurant status flow
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (order.status) {
                    "PENDING" -> {
                        Button(
                            onClick = onAccept,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary)
                        ) {
                            Text("قبول والتحضير 👨‍🍳", color = Color.White)
                        }
                    }
                    "PREPARING" -> {
                        Button(
                            onClick = onReady,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                        ) {
                            Text("جاهز للتسليم للسايق 📦", color = Color.White)
                        }
                    }
                    else -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (order.status == "READY") "بانتظار قبول سائق" else "السائق بالخارج لتوصيله",
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Chat with Customer button
                FilledTonalButton(
                    onClick = onJoinChat,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Filled.Chat, "Chat", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("المحادثة")
                }
            }
        }
    }
}

// ---------------- DRIVER PERSPECTIVE WORKFLOW ----------------

@Composable
fun DriverWorkflow(viewModel: TawseelViewModel) {
    val screen by viewModel.driverScreen.collectAsState()
    val orders by viewModel.allOrders.collectAsState()

    val availableJobs = orders.filter { it.status == "READY" }
    val myDeliveries = orders.filter { it.status == "PICKED_UP" }

    if (screen == "AVAILABLE_JOBS") {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "طلبات التوصيل المتاحة بالرياض 🚴",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (availableJobs.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.LocalShipping,
                                contentDescription = "None",
                                tint = TextGray,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لا توجد طلبات معلقة بانتظار سائق حالياً",
                                fontSize = 13.sp,
                                color = TextGray
                            )
                        }
                    }
                }
            } else {
                items(availableJobs) { order ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("طلب توصيل رقم #${order.id}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Surface(
                                    color = BentoSecondary.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "جاهز للاستلام",
                                        color = BentoSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("المطعم: ${order.restaurantName}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("موقع العميل: ${order.deliveryAddress}", fontSize = 12.sp, color = TextGray)
                            Text("الأكلات: ${order.itemsSummary}", fontSize = 12.sp, color = TextGray, maxLines = 1, overflow = TextOverflow.Ellipsis)

                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("أجر التوصيل لك:", fontSize = 11.sp, color = TextGray)
                                    Text("15.00 ريال", color = AccentGreen, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                }
                                Button(
                                    onClick = { viewModel.acceptDelivery(order.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("قبول وتوصيل الطلب 🚴", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Active Accepted Delivery Screen
        val currentOrder = myDeliveries.firstOrNull()

        if (currentOrder == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = "Empty",
                        tint = TextGray,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "ليس لديك أي طلب توصيل نشط",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اذهب إلى تبويب 'طلبات التوصيل' واقبل طلباً لبدء رحلة التوصيل وكسب المال!",
                        fontSize = 13.sp,
                        color = TextGray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.setDriverScreen("AVAILABLE_JOBS") },
                        colors = ButtonDefaults.buttonColors(containerColor = BentoPrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("عرض الطلبات المتاحة")
                    }
                }
            }
        } else {
            // Display active delivery tracking & slider to complete
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = "رحلة التوصيل النشطة رقم #${currentOrder.id} 🚴",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Interactive live map showing driver's progress
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        DeliveryMapCanvas(
                            driverLat = currentOrder.driverLatitude,
                            driverLng = currentOrder.driverLongitude,
                            status = currentOrder.status
                        )
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("وجهة التوصيل والعميل:", fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("العميل: ${currentOrder.customerName}", fontSize = 13.sp)
                            Text("الموقع: ${currentOrder.deliveryAddress}", fontSize = 13.sp, color = BentoPrimary, fontWeight = FontWeight.Bold)
                            Text("المطعم: ${currentOrder.restaurantName}", fontSize = 12.sp, color = TextGray)

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(thickness = 0.5.dp)
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("دخل التوصيل الصافي:", fontSize = 12.sp, color = TextGray)
                                Text("15.00 ريال", color = AccentGreen, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                // Chat with parties module inside Driver portal
                item {
                    Text(
                        text = "دردشة الرحلة السريعة 💬",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    OrderChatModule(orderId = currentOrder.id, viewModel = viewModel)
                }

                // Huge delivery completion button
                item {
                    Button(
                        onClick = { viewModel.completeDelivery(currentOrder.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Icon(Icons.Filled.DoneAll, "Complete", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "تم التوصيل وتسليم الطلب للعميل ✅",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

// ---------------- COMMON MAP CANVAS AND TIMELINE COMPONENTS ----------------

@Composable
fun DeliveryMapCanvas(
    driverLat: Double,
    driverLng: Double,
    status: String,
    modifier: Modifier = Modifier
) {
    // Coordinate Bounds interpolation
    val startLat = 24.7136
    val startLng = 46.6753
    val endLat = 24.7500
    val endLng = 46.7000

    val latDiff = endLat - startLat
    val progress = if (latDiff != 0.0) {
        ((driverLat - startLat) / latDiff).coerceIn(0.0, 1.0)
    } else 0.0

    val pulseValue = rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 8f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFE8ECEF))
    ) {
        val w = size.width
        val h = size.height

        // 1. Draw Simulated Riyadh Streets / Grid Background
        drawRect(color = Color(0xFFE3E8EC)) // base sand/light-grey color

        // Horizontal roads
        drawLine(color = Color.White, start = Offset(0f, h * 0.25f), end = Offset(w, h * 0.25f), strokeWidth = 14f)
        drawLine(color = Color.White, start = Offset(0f, h * 0.5f), end = Offset(w, h * 0.5f), strokeWidth = 20f)
        drawLine(color = Color.White, start = Offset(0f, h * 0.75f), end = Offset(w, h * 0.75f), strokeWidth = 14f)

        // Vertical roads
        drawLine(color = Color.White, start = Offset(w * 0.3f, 0f), end = Offset(w * 0.3f, h), strokeWidth = 16f)
        drawLine(color = Color.White, start = Offset(w * 0.7f, 0f), end = Offset(w * 0.7f, h), strokeWidth = 16f)

        // Parks (Riyadh green spaces)
        drawRoundRect(
            color = Color(0xFFC8E6C9),
            topLeft = Offset(w * 0.05f, h * 0.05f),
            size = androidx.compose.ui.geometry.Size(w * 0.2f, h * 0.15f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f)
        )
        drawRoundRect(
            color = Color(0xFFC8E6C9),
            topLeft = Offset(w * 0.78f, h * 0.55f),
            size = androidx.compose.ui.geometry.Size(w * 0.18f, h * 0.35f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f)
        )

        // 2. Define route key coordinates (curve from restaurant to customer)
        val restaurantPos = Offset(w * 0.18f, h * 0.78f)
        val customerPos = Offset(w * 0.82f, h * 0.22f)

        // Dotted delivery path line
        drawLine(
            color = Color.DarkGray.copy(alpha = 0.3f),
            start = restaurantPos,
            end = customerPos,
            strokeWidth = 4f,
            cap = StrokeCap.Round,
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
        )

        // Draw already traversed path if driver picked up
        if (status == "PICKED_UP") {
            val driverPos = Offset(
                x = restaurantPos.x + (customerPos.x - restaurantPos.x) * progress.toFloat(),
                y = restaurantPos.y + (customerPos.y - restaurantPos.y) * progress.toFloat()
            )
            drawLine(
                color = BentoPrimary,
                start = restaurantPos,
                end = driverPos,
                strokeWidth = 6f,
                cap = StrokeCap.Round
            )

            // Pulse glowing driver GPS signal
            drawCircle(
                color = BentoPrimary.copy(alpha = 0.25f),
                radius = pulseValue.value + 12f,
                center = driverPos
            )
            drawCircle(
                color = BentoPrimary,
                radius = 8f,
                center = driverPos
            )
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = driverPos
            )
        } else if (status == "DELIVERED") {
            // Driver is at Customer
            drawCircle(
                color = AccentGreen,
                radius = 8f,
                center = customerPos
            )
        } else {
            // Status is Pending / Preparing / Ready: Driver is waiting at restaurant
            drawCircle(
                color = BentoPrimary.copy(alpha = 0.25f),
                radius = pulseValue.value + 10f,
                center = restaurantPos
            )
            drawCircle(
                color = BentoPrimary,
                radius = 7f,
                center = restaurantPos
            )
        }

        // 3. Draw Pins
        // Restaurant Pin
        drawCircle(
            color = BentoPrimary,
            radius = 16f,
            center = restaurantPos
        )
        drawCircle(
            color = Color.White,
            radius = 12f,
            center = restaurantPos
        )
        drawCircle(
            color = BentoPrimary,
            radius = 5f,
            center = restaurantPos
        )

        // Customer Home Pin
        drawCircle(
            color = AccentBlue,
            radius = 16f,
            center = customerPos
        )
        drawCircle(
            color = Color.White,
            radius = 12f,
            center = customerPos
        )
        drawCircle(
            color = AccentBlue,
            radius = 5f,
            center = customerPos
        )
    }
}

@Composable
fun OrderTimeline(status: String) {
    val steps = listOf(
        TimelineStep("PENDING", "تم إرسال الطلب", "بانتظار قبول المطعم", Icons.Filled.ReceiptLong),
        TimelineStep("PREPARING", "قيد التحضير", "المطعم يجهز طلبك الآن", Icons.Filled.Restaurant),
        TimelineStep("READY", "جاهز للتوصيل", "تم التجهيز بانتظار السائق", Icons.Filled.Inventory2),
        TimelineStep("PICKED_UP", "في الطريق إليك", "الكابتن يستقل دراجته نحوك", Icons.Filled.DirectionsBike),
        TimelineStep("DELIVERED", "تم التوصيل بنجاح", "استمتع بوجبتك اللذيذة!", Icons.Filled.CheckCircle)
    )

    val currentActiveIndex = steps.indexOfFirst { it.status == status }.coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "حالة الرحلة المباشرة:",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(16.dp))

            steps.forEachIndexed { index, step ->
                val isCompleted = index <= currentActiveIndex
                val isCurrent = index == currentActiveIndex
                val tintColor = if (isCompleted) {
                    if (status == "DELIVERED") AccentGreen else BentoPrimary
                } else TextGray

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Vertical node line and circle drawing
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isCurrent) tintColor else tintColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = step.icon,
                                contentDescription = null,
                                tint = if (isCurrent) Color.White else tintColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        if (index < steps.size - 1) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(28.dp)
                                    .background(if (index < currentActiveIndex) tintColor else TextGray.copy(alpha = 0.3f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = step.title,
                            fontWeight = if (isCurrent) FontWeight.Black else FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isCurrent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = step.subtitle,
                            fontSize = 11.sp,
                            color = TextGray
                        )
                    }
                }
            }
        }
    }
}

data class TimelineStep(
    val status: String,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun OrderChatModule(
    orderId: Int,
    viewModel: TawseelViewModel
) {
    val messages by viewModel.chatMessages.collectAsState()
    var messageText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Scroll chat to bottom whenever message log increases
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .border(1.dp, MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Chat messages log body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))
                    .padding(8.dp)
            ) {
                if (messages.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "ابدأ الكتابة للتنسيق والاتفاق السريع 💬",
                            fontSize = 11.sp,
                            color = TextGray,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(messages) { msg ->
                            val currentRole = viewModel.currentRole.collectAsState().value
                            val isMe = msg.senderRole == currentRole

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.Start else Arrangement.End
                            ) {
                                Card(
                                    shape = RoundedCornerShape(
                                        topStart = 12.dp,
                                        topEnd = 12.dp,
                                        bottomStart = if (isMe) 0.dp else 12.dp,
                                        bottomEnd = if (isMe) 12.dp else 0.dp
                                    ),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isMe) BentoPrimary else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    modifier = Modifier.widthIn(max = 210.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = msg.senderName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = if (isMe) Color.White.copy(alpha = 0.8f) else TextGray
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = msg.message,
                                            fontSize = 12.sp,
                                            color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Chat text input box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("chat_input_field"),
                    placeholder = { Text("اكتب رسالة هنا...", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (messageText.isNotBlank()) {
                            viewModel.sendChatMessage(orderId, messageText)
                            messageText = ""
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .background(BentoPrimary, CircleShape)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// ---------------- STATUS CONVERSION HELPERS ----------------

fun getStatusLabel(status: String): String {
    return when (status) {
        "PENDING" -> "قيد الانتظار ⌛"
        "PREPARING" -> "قيد التحضير 👨‍🍳"
        "READY" -> "جاهز للتوصيل 📦"
        "PICKED_UP" -> "في الطريق إليك 🚴"
        "DELIVERED" -> "تم التوصيل بنجاح ✅"
        else -> status
    }
}

fun getStatusColor(status: String): Color {
    return when (status) {
        "PENDING" -> AccentYellow
        "PREPARING" -> BentoSecondary
        "READY" -> AccentBlue
        "PICKED_UP" -> BentoPrimary
        "DELIVERED" -> AccentGreen
        else -> Color.Gray
    }
}
