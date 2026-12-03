/**************************************************************************/
/*  GodezSafImporter.kt                                                   */
/**************************************************************************/
/*                         This file is part of:                          */
/*                             GODOT ENGINE                               */
/*                        https://godotengine.org                         */
/**************************************************************************/
/* Copyright (c) 2014-present Godot Engine contributors (see AUTHORS.md). */
/* Copyright (c) 2007-2014 Juan Linietsky, Ariel Manzur.                  */
/*                                                                        */
/* Permission is hereby granted, free of charge, to any person obtaining  */
/* a copy of this software and associated documentation files (the        */
/* "Software"), to deal in the Software without restriction, including    */
/* without limitation the rights to use, copy, modify, merge, publish,    */
/* distribute, sublicense, and/or sell copies of the Software, and to     */
/* permit persons to whom the Software is furnished to do so, subject to  */
/* the following conditions:                                              */
/*                                                                        */
/* The above copyright notice and this permission notice shall be         */
/* included in all copies or substantial portions of the Software.        */
/*                                                                        */
/* THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,        */
/* EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF     */
/* MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. */
/* IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY   */
/* CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,   */
/* TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE      */
/* SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.                 */
/**************************************************************************/

package org.godotengine.godot.io

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

/**
 * Copies documents selected through Android's Storage Access Framework into a
 * Godot project directory. Existing files are never overwritten.
 *
 * This is deliberately separate from the regular FilePicker callback: importing
 * assets must not change the semantics of Godot's normal open/save dialogs.
 */
internal class GodezSafImporter(private val context: Context, projectDirectory: File) {
	data class Result(
		val copiedFiles: Int,
		val skippedFiles: Int,
		val failedFiles: Int,
		val copiedBytes: Long
	)

	private val projectRoot = projectDirectory.canonicalFile
	private var copiedFiles = 0
	private var skippedFiles = 0
	private var failedFiles = 0
	private var copiedBytes = 0L

	fun import(uriStrings: Array<String>): Result {
		copiedFiles = 0
		skippedFiles = 0
		failedFiles = 0
		copiedBytes = 0L
		if (!projectRoot.exists() || !projectRoot.isDirectory) {
			throw IOException("Project resource directory is unavailable: $projectRoot")
		}
		for (uriString in uriStrings) {
			try {
				val uri = Uri.parse(uriString)
				val document = if (uriString.contains("/tree/")) {
					DocumentFile.fromTreeUri(context, uri)
				} else {
					DocumentFile.fromSingleUri(context, uri)
				}
				if (document == null || !document.exists()) {
					failedFiles++
					continue
				}
				copyDocument(document, projectRoot)
			} catch (e: Exception) {
				failedFiles++
				Log.w(TAG, "Unable to import selected SAF item: $uriString", e)
			}
		}
		return Result(copiedFiles, skippedFiles, failedFiles, copiedBytes)
	}

	private fun copyDocument(document: DocumentFile, destinationDirectory: File) {
		val name = safeName(document.name)
		if (name == null) {
			failedFiles++
			return
		}
		val destination = File(destinationDirectory, name).canonicalFile
		val rootPrefix = if (projectRoot.path.endsWith(File.separator)) projectRoot.path else projectRoot.path + File.separator
		if (!destination.path.startsWith(rootPrefix)) {
			failedFiles++
			return
		}

		if (document.isDirectory) {
			if (destination.exists() && !destination.isDirectory) {
				skippedFiles++
				return
			}
			if (!destination.exists() && !destination.mkdirs()) {
				failedFiles++
				return
			}
			val children = document.listFiles()
			for (child in children) {
				try {
					copyDocument(child, destination)
				} catch (e: Exception) {
					failedFiles++
					Log.w(TAG, "Unable to import SAF child: ${child.uri}", e)
				}
			}
			return
		}

		if (destination.exists()) {
			skippedFiles++
			return
		}
		if (destination.parentFile?.isDirectory != true) {
			failedFiles++
			return
		}
		if (!destination.createNewFile()) {
			skippedFiles++
			return
		}

		try {
			val input = context.contentResolver.openInputStream(document.uri)
				?: throw IOException("Unable to open selected document: ${document.uri}")
			input.use { source ->
				FileOutputStream(destination, false).use { output ->
					val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
					while (true) {
						val count = source.read(buffer)
						if (count < 0) {
							break
						}
						output.write(buffer, 0, count)
						copiedBytes += count
					}
					output.fd.sync()
				}
			}
			copiedFiles++
		} catch (e: Exception) {
			destination.delete()
			failedFiles++
			Log.w(TAG, "Unable to copy SAF document: ${document.uri}", e)
		}
	}

	private fun safeName(rawName: String?): String? {
		if (rawName.isNullOrBlank() || rawName == "." || rawName == "..") {
			return null
		}
		if (rawName.contains('/') || rawName.contains('\\') || rawName.any { it.code < 32 }) {
			return null
		}
		return rawName
	}

	companion object {
		private val TAG = GodezSafImporter::class.java.simpleName
	}
}
