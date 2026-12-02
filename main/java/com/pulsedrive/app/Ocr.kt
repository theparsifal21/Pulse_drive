package com.pulsedrive.app
import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

fun parseLines(lines:List<String>):List<Pair<String,String>>{val ignore=setOf("liked songs","home","search","your library","premium","create","spotify","downloaded","shuffle","play","add songs");val clean=lines.map{it.trim().replace(Regex("^[E•·]\\s+"),"")}.filter{it.isNotBlank() && normalize(it) !in ignore && !it.matches(Regex("[0-9:% .]+")) && it!="E"};return clean.chunked(2).filter{it.size==2}.map{it[0] to it[1]}.distinctBy{normalize(it.first)+normalize(it.second)}}
suspend fun recognize(c:Context,u:Uri):List<Pair<String,String>> = suspendCoroutine{cont->val client=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);try{client.process(InputImage.fromFilePath(c,u)).addOnSuccessListener{r->client.close();cont.resume(parseLines(r.textBlocks.flatMap{it.lines}.sortedBy{it.boundingBox?.top ?: 0}.map{it.text}))}.addOnFailureListener{client.close();cont.resumeWithException(it)}}catch(e:Exception){client.close();cont.resumeWithException(e)}}
