package com.example.socket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.socket.ui.theme.SocketTheme
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.emitter.Emitter
import org.json.JSONException
import org.json.JSONObject
import java.net.URISyntaxException

class MainActivity : ComponentActivity() {
    private lateinit var mSocket: Socket

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            mSocket = IO.socket("http://chat.socket.io")
        } catch (e: URISyntaxException) {
            e.printStackTrace()
        }

        enableEdgeToEdge()
        setContent {
            SocketTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ChatScreen(
                        socket = mSocket,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mSocket.disconnect()
    }
}

@Composable
fun ChatScreen(socket: Socket, modifier: Modifier = Modifier) {
    val messages = remember { mutableStateListOf<Pair<String, String>>() } // Pair<username, message>
    var text by remember { mutableStateOf("") }
    val username = "Customer" // Assume this is customer side; change to "Manager" for other side

    LaunchedEffect(Unit) {
        socket.on("new message", Emitter.Listener { args ->
            val data = args[0] as JSONObject
            var receivedUsername: String
            var message: String
            try {
                receivedUsername = data.getString("username")
                message = data.getString("message")
                messages.add(Pair(receivedUsername, message))
            } catch (e: JSONException) {
                e.printStackTrace()
            }
        })
        socket.connect()
    }

    Column(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            items(messages) { msg ->
                Text(
                    text = "${msg.first}: ${msg.second}",
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.weight(1f),
                label = { Text("Enter message") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(onClick = {
                if (text.isNotBlank()) {
                    val data = JSONObject()
                    data.put("username", username)
                    data.put("message", text)
                    socket.emit("new message", data)
                    text = ""
                }
            }) {
                Text("Send")
            }
        }
    }
}