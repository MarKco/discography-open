package com.ilsecondodasinistra.discography.core.ui

import androidx.core.content.FileProvider

/**
 * Its own class (the Settings module has a plain FileProvider for the backup file, and two providers of one class can't be merged into
 * one manifest): hands the shared picture to the Sharesheet.
 */
class ShareFileProvider : FileProvider()
