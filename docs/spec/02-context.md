## Context
The application uploads videos to YouTube. Its main feature is a very powerful
template engine: users can write their own C# code in a frontend, and the app
compiles and runs it via reflection to determine upload metadata (title,
description, tags and so on). The app also ships built-in C# helper functions
that user scripts can call.

The most powerful feature built on templates is the "AutoUploader": users
select directories, which are monitored while the app runs. Whenever a new
video file appears that is accessible (write access is possible), it is added
to the upload queue. The most suitable template is chosen for the file, and
that template's script automatically determines title, description, tags and
other metadata.

Templates belong to a YouTube account. The account that owns the selected
template is the account the video is uploaded to. The old application
supports only a single YouTube account. The new application will also support
only one account at first, but must be built so that multiple accounts can be
added later without redesign.

The old application talked to YouTube through its own hand-written HTTP
requests and its own request/response classes, without any Google library.
The new application must use Google's official client library instead.

The old application can resume interrupted uploads. The new application must
support this from the first version.

The old application stored all its data in JSON files. This was buggy and led
to data loss, which is a main reason for the rewrite's new storage design.

The old application is available in German only.

Three further features are planned for later versions: (1) a web frontend to
control the app from another device in the same local network, (2) an HTTP
API that lets one uploader remote control another uploader in the same
network, and (3) a full command line interface (CLI) with an automated mode
and an interactive mode. None of them is part of this task, but the design
must make all of them easy to add later, as described in the sections on
preparing for them.

The C# source code is located at: legacy-csharp/.

