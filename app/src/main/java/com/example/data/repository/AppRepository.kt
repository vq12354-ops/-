package com.example.data.repository

import com.example.data.local.OrderDao
import com.example.data.model.ChatMessageEntity
import com.example.data.model.NotificationEntity
import com.example.data.model.OrderEntity
import kotlinx.coroutines.flow.Flow

class AppRepository(private val orderDao: OrderDao) {

    val allOrders: Flow<List<OrderEntity>> = orderDao.getAllOrders()

    fun getOrderById(orderId: Int): Flow<OrderEntity?> = orderDao.getOrderById(orderId)

    fun getNotificationsForRole(role: String): Flow<List<NotificationEntity>> =
        orderDao.getNotificationsForRole(role)

    fun getChatMessagesForOrder(orderId: Int): Flow<List<ChatMessageEntity>> =
        orderDao.getChatMessagesForOrder(orderId)

    suspend fun insertOrder(order: OrderEntity): Long {
        val orderId = orderDao.insertOrder(order)
        // Notify Restaurant that a new order has been received
        orderDao.insertNotification(
            NotificationEntity(
                orderId = orderId.toInt(),
                recipientRole = "RESTAURANT",
                title = "طلب جديد قادم! 🍔",
                message = "تلقيت طلباً جديداً بقيمة ${String.format("%.2f", order.totalPrice)} ريال من ${order.customerName}."
            )
        )
        return orderId
    }

    suspend fun updateOrder(order: OrderEntity) {
        orderDao.updateOrder(order)
    }

    suspend fun updateOrderStatus(orderId: Int, newStatus: String, driverName: String? = null) {
        // Fetch current state
        orderDao.getOrderById(orderId).collect { order ->
            if (order != null && order.status != newStatus) {
                val updatedOrder = order.copy(
                    status = newStatus,
                    driverName = driverName ?: order.driverName,
                    updatedAt = System.currentTimeMillis()
                )
                orderDao.updateOrder(updatedOrder)

                // Generate automatic smart notifications based on transitions
                when (newStatus) {
                    "PREPARING" -> {
                        // Notify Customer
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "CUSTOMER",
                                title = "بدأ تحضير طلبك 👨‍🍳",
                                message = "المطعم بدأ بتحضير طلبك الآن في المطبخ!"
                            )
                        )
                    }
                    "READY" -> {
                        // Notify Customer
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "CUSTOMER",
                                title = "الطلب جاهز للتوصيل! ✨",
                                message = "تم تحضير طلبك بالكامل وهو بانتظار السائق للاستلام."
                            )
                        )
                        // Notify Drivers
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "DRIVER",
                                title = "طلب جديد جاهز للاستلام! 📦",
                                message = "هناك طلب جاهز للتوصيل من ${order.restaurantName} إلى ${order.deliveryAddress}."
                            )
                        )
                    }
                    "PICKED_UP" -> {
                        val dName = driverName ?: order.driverName ?: "السائق"
                        // Notify Customer
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "CUSTOMER",
                                title = "طلبك في الطريق إليك! 🚴",
                                message = "استلم $dName طلبك وهو في طريقه إليك الآن."
                            )
                        )
                        // Notify Restaurant
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "RESTAURANT",
                                title = "تم استلام الطلب للتوصيل 📦",
                                message = "استلم السائق $dName الطلب رقم #$orderId للتوجه إلى العميل."
                            )
                        )
                    }
                    "DELIVERED" -> {
                        // Notify Customer
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "CUSTOMER",
                                title = "وصل طلبك! بالعافية! 🎉🍔",
                                message = "تم تسليم طلبك بنجاح. شكراً لتعاملك معنا!"
                            )
                        )
                        // Notify Restaurant
                        orderDao.insertNotification(
                            NotificationEntity(
                                orderId = orderId,
                                recipientRole = "RESTAURANT",
                                title = "تم التوصيل بنجاح! ✅",
                                message = "سلم السائق الطلب رقم #$orderId للعميل بنجاح."
                            )
                        )
                    }
                }
            }
            // We only need to collect one emission to avoid infinite loop
            return@collect
        }
    }

    suspend fun updateDriverLocation(orderId: Int, lat: Double, lng: Double) {
        orderDao.getOrderById(orderId).collect { order ->
            if (order != null) {
                orderDao.updateOrder(
                    order.copy(
                        driverLatitude = lat,
                        driverLongitude = lng,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            return@collect
        }
    }

    suspend fun insertChatMessage(message: ChatMessageEntity) {
        orderDao.insertChatMessage(message)

        // Find the order to notify other parties in chat
        orderDao.getOrderById(message.orderId).collect { order ->
            if (order != null) {
                val rolesToNotify = listOf("CUSTOMER", "RESTAURANT", "DRIVER")
                    .filter { it != message.senderRole }

                for (role in rolesToNotify) {
                    // Only notify driver if driver is assigned
                    if (role == "DRIVER" && order.driverName == null) continue

                    orderDao.insertNotification(
                        NotificationEntity(
                            orderId = message.orderId,
                            recipientRole = role,
                            title = "رسالة جديدة 💬",
                            message = "من ${message.senderName}: ${message.message}"
                        )
                    )
                }
            }
            return@collect
        }
    }

    suspend fun markNotificationsAsRead(role: String) {
        orderDao.markNotificationsAsRead(role)
    }
}
