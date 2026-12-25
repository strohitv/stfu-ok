package ink.stroh.stfuok.playlistservice.control

import ink.stroh.stfuok.playlistservice.client.PlaylistServiceClient
import ink.stroh.stfuok.playlistservice.client.PlaylistServiceConnection

/** Builds the PS6 client for a connection (HttpPlaylistServiceClient in the program, a fake in tests). */
fun interface ClientFactory : (PlaylistServiceConnection) -> PlaylistServiceClient
