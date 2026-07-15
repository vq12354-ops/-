package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ChatMessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import com.example.data.repository.AppRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TawseelViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AppRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = AppRepository(database.orderDao())
    }

    // Role / Perspective: CUSTOMER, RESTAURANT, DRIVER
    private val _currentRole = MutableStateFlow("CUSTOMER")
    val currentRole: StateFlow<String> = _currentRole.asStateFlow()

    // Navigation sub-states (for each role)
    // For Customer: "HOME", "CART", "TRACKING"
    private val _customerScreen = MutableStateFlow("HOME")
    val customerScreen: StateFlow<String> = _customerScreen.asStateFlow()

    // For Restaurant: "ORDERS", "HISTORY"
    private val _restaurantScreen = MutableStateFlow("ORDERS")
    val restaurantScreen: StateFlow<String> = _restaurantScreen.asStateFlow()

    // For Driver: "AVAILABLE_JOBS", "MY_DELIVERY"
    private val _driverScreen = MutableStateFlow("AVAILABLE_JOBS")
    val driverScreen: StateFlow<String> = _driverScreen.asStateFlow()

    // Selected order for detailed tracking/chat
    private val _selectedOrderId = MutableStateFlow<Int?>(null)
    val selectedOrderId: StateFlow<Int?> = _selectedOrderId.asStateFlow()

    // Cart items for customer (Item Name -> Quantity)
    private val _cart = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cart: StateFlow<Map<String, Int>> = _cart.asStateFlow()

    // Menu list
    val menuItems = listOf(
        MenuItem("برجر دبل تشيز 🍔", "لحم بلدي مشوي مع شريحتين جبنة وصلصة تيسير الخاصة", 35.0),
        MenuItem("بيتزا شاورما مميزة 🍕", "عجينة إيطالية رقيقة مغطاة بقطع الشاورما والجبن السائل", 45.0),
        MenuItem("شاورما عربي دبل 🌯", "شاورما دجاج بخبز الصاج مع بطاطس وثومية حارة", 22.0),
        MenuItem("كابسة لحم حاشي 🍛", "أرز بسمتي مع لحم الحاشي الطري والبهارات السعودية الأصيلة", 65.0),
        MenuItem("كنافة نابلسية بالجبنة 🍯", "كنافة مقرمشة بالجبن العكاوي السائح والقطر الدافئ", 18.0),
        MenuItem("عصير برتقال طبيعي 🍊", "عصير طازج معصور بارد بدون سكر مضاف", 12.0)
    )

    // Room Flows
    val allOrders: StateFlow<List<OrderEntity>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerNotifications: StateFlow<List<NotificationEntity>> = repository.getNotificationsForRole("CUSTOMER")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val restaurantNotifications: StateFlow<List<NotificationEntity>> = repository.getNotificationsForRole("RESTAURANT")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val driverNotifications: StateFlow<List<NotificationEntity>> = repository.getNotificationsForRole("DRIVER")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live chat and selected order flow
    private val _chatMessages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessageEntity>> = _chatMessages.asStateFlow()

    private val _currentTrackingOrder = MutableStateFlow<OrderEntity?>(null)
    val currentTrackingOrder: StateFlow<OrderEntity?> = _currentTrackingOrder.asStateFlow()

    // Tracking movement jobs mapped by Order ID
    private val simulationJobs = mutableMapOf<Int, Job>()

    init {
        // Observe selected order changes to reload chats and details
        viewModelScope.launch {
            selectedOrderId.collect { orderId ->
                if (orderId != null) {
                    launch {
                        repository.getChatMessagesForOrder(orderId).collect { messages ->
                            _chatMessages.value = messages
                        }
                    }
                    launch {
                        repository.getOrderById(orderId).collect { order ->
                            _currentTrackingOrder.value = order
                        }
                    }
                } else {
                    _chatMessages.value = emptyList()
                    _currentTrackingOrder.value = null
                }
            }
        }
    }

    fun setRole(role: String) {
        _currentRole.value = role
        // Mark notifications of this role as read
        viewModelScope.launch {
            repository.markNotificationsAsRead(role)
        }
    }

    fun setCustomerScreen(screen: String) {
        _customerScreen.value = screen
    }

    fun setRestaurantScreen(screen: String) {
        _restaurantScreen.value = screen
    }

    fun setDriverScreen(screen: String) {
        _driverScreen.value = screen
    }

    fun selectOrder(orderId: Int?) {
        _selectedOrderId.value = orderId
    }

    // Cart operations
    fun addToCart(itemName: String) {
        val current = _cart.value.toMutableMap()
        current[itemName] = (current[itemName] ?: 0) + 1
        _cart.value = current
    }

    fun removeFromCart(itemName: String) {
        val current = _cart.value.toMutableMap()
        val count = current[itemName] ?: 0
        if (count > 1) {
            current[itemName] = count - 1
        } else {
            current.remove(itemName)
        }
        _cart.value = current
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    fun placeOrder(address: String, restaurantName: String = "شواية ومطابخ التيسير 🥩") {
        val cartItems = _cart.value
        if (cartItems.isEmpty()) return

        val summary = cartItems.entries.joinToString(", ") { "${it.value}x ${it.key.substringBefore(" ")}" }
        val price = cartItems.entries.sumOf { entry ->
            val menuItem = menuItems.find { it.name == entry.key }
            (menuItem?.price ?: 0.0) * entry.value
        } + 15.0 // 15 SAR delivery fee

        viewModelScope.launch {
            val order = OrderEntity(
                customerName = "أحمد القحطاني 🧑",
                restaurantName = restaurantName,
                status = "PENDING",
                itemsSummary = summary,
                totalPrice = price,
                deliveryAddress = address
            )
            val orderId = repository.insertOrder(order)
            selectOrder(orderId.toInt())
            clearCart()
            setCustomerScreen("TRACKING")
        }
    }

    // Restaurant Operations
    fun acceptOrder(orderId: Int) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, "PREPARING")
        }
    }

    fun markOrderReady(orderId: Int) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, "READY")
        }
    }

    // Driver Operations
    fun acceptDelivery(orderId: Int, driverName: String = "الكابتن مشعل 🚴") {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, "PICKED_UP", driverName)
            // Start simulation of GPS location updates
            startDriverSimulation(orderId)
        }
    }

    fun completeDelivery(orderId: Int) {
        viewModelScope.launch {
            // Cancel simulation
            simulationJobs[orderId]?.cancel()
            simulationJobs.remove(orderId)

            repository.updateOrderStatus(orderId, "DELIVERED")
        }
    }

    // Send chat message
    fun sendChatMessage(orderId: Int, message: String) {
        if (message.isBlank()) return
        val senderRole = _currentRole.value
        val senderName = when (senderRole) {
            "CUSTOMER" -> "أحمد (العميل) 🧑"
            "RESTAURANT" -> "إدارة المطعم 👨‍🍳"
            "DRIVER" -> "الكابتن مشعل (السائق) 🚴"
            else -> "مجهول"
        }
        viewModelScope.launch {
            val chat = ChatMessageEntity(
                orderId = orderId,
                senderRole = senderRole,
                senderName = senderName,
                message = message
            )
            repository.insertChatMessage(chat)
        }
    }

    // GPS Simulation for Live Map Tracking
    private fun startDriverSimulation(orderId: Int) {
        simulationJobs[orderId]?.cancel() // cancel existing if any

        val job = viewModelScope.launch {
            // Riyadh coordinates: Restaurant (24.7136, 46.6753) to Customer (24.7500, 46.7000)
            val startLat = 24.7136
            val startLng = 46.6753
            val endLat = 24.7500
            val endLng = 46.7000

            val totalSteps = 20
            var currentStep = 0

            while (currentStep <= totalSteps) {
                val progress = currentStep.toDouble() / totalSteps
                val lat = startLat + (endLat - startLat) * progress
                val lng = startLng + (endLng - startLng) * progress

                repository.updateDriverLocation(orderId, lat, lng)

                // If driver has reached close to the end, keep updating or stop
                currentStep++
                delay(1500) // Update location every 1.5 seconds
            }
        }
        simulationJobs[orderId] = job
    }

    override fun onCleared() {
        super.onCleared()
        simulationJobs.values.forEach { it.cancel() }
    }
}

data class MenuItem(
    val name: String,
    val description: String,
    val price: Double
)
