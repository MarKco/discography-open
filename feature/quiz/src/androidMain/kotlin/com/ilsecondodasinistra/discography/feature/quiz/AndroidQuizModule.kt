package com.ilsecondodasinistra.discography.feature.quiz

import org.koin.dsl.module

/** Android's cover cropper (decodes the cover bitmap). */
fun androidQuizModule() = module {
    single<CoverCropper> { AndroidCoverCropper(get()) }
}
