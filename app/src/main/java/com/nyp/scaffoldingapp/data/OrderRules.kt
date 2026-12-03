package com.nyp.scaffoldingapp.data

// this file was supposed to do more actually, like a progress bar and stuff

// show the final status based on how the user ordered
fun orderStatusLabel(mode: OrderMode): String =
    if (mode == OrderMode.DELIVERY) "Delivered" else "Collected"
