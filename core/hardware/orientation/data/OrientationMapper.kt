package com.personal.peritafield.core.hardware.orientation.data

import com.personal.peritafield.core.hardware.orientation.domain.model.HeadingModel

fun Float.toHeadingModel(): HeadingModel = HeadingModel(degrees = this)
