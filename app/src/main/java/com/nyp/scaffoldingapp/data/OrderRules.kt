package com.nyp.scaffoldingapp.data

// show the final status based on how the user ordered
fun orderStatusLabel(mode: OrderMode): String =
    if (mode == OrderMode.DELIVERY) "Delivered" else "Collected"
