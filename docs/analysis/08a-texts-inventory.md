# 08a Inventory of user-visible German texts (appendix to 08, step A8)

Generated from legacy-csharp/ by a throw-away script (not committed) that
collects: designer `.Text`, `.Title`, `.Filter`, `.Description`,
`.HeaderText`, combo box items and tooltips; and in code: message boxes,
tray balloons, mail subjects and texts assigned to labels or status fields.
Logging, comments and the Twitter, StandardUploader sources are skipped.
In code texts, C# interpolations are replaced by numbered placeholders
`{0}`, `{1}`, ... as MessageFormat would use them; `⏎` marks a line break.
Texts the script cannot see are listed in 08 section 2.3.

Columns: View = id from 02-ui.md; v1 = whether the text is needed in
version 1 ("no (design only)" = playlist service, "no (dead)" = unused
control, "per A9" = Updater helper, depends on the install approach);
Proposed key = a mechanical proposal following 08 section 2.2 (control or
method names from the old code), to be renamed when the views are built.

| View | v1 | Source | Proposed key | German text |
|---|---|---|---|---|
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:89 | -.finishAction | Am Ende: |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:97 | -.finishAction.item1 | Nichts tun |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:98 | -.finishAction.item2 | Programm schließen |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:99 | -.finishAction.item3 | Herunterfahren |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:115 | -.choseProcesses | Programmenden abwarten |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:141 | -.queueStatus | Die Warteschlange ist gestoppt |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:155 | -.queueStatus2 | Start! |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:175 | -.startAutouploaderbutton | Start! |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.Designer.cs:189 | -.autoUploaderState | Es werden keine Videos automatisch hinzugefügt |
| C5 | yes | STFU.Executable.AutoUploader/Controls/ChooseSingleStartTimeControl.Designer.cs:57 | startTimeSettings.main | Für alle nicht eingestellen Pfade: |
| C5 | yes | STFU.Executable.AutoUploader/Controls/ChooseSingleStartTimeControl.Designer.cs:105 | startTimeSettings.shouldOverridePublishAt | Eigener Startzeitpunkt:  |
| C5 | yes | STFU.Executable.AutoUploader/Controls/ChooseSingleStartTimeControl.Designer.cs:133 | startTimeSettings.customStartPoint | Eigener Starttag:  |
| C5 | yes | STFU.Executable.AutoUploader/Controls/ChooseSingleStartTimeControl.Designer.cs:161 | startTimeSettings.dontObservePath | Pfad dieses mal nicht überwachen |
| C5 | yes | STFU.Executable.AutoUploader/Controls/ChooseSingleStartTimeControl.Designer.cs:176 | startTimeSettings.uploadVideosPrivate | Videos privat hochladen |
| C5 | yes | STFU.Executable.AutoUploader/Controls/ChooseSingleStartTimeControl.Designer.cs:194 | startTimeSettings.explanation | Die hier gesetzten Einstellungen zählen für alle Pfade, für die nichts anderes angegeben wird. |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:90 | -.refreshTimer.text1 | Die Warteschlange ist gestoppt |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:91 | -.refreshTimer.text2 | Start! |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:95 | -.refreshTimer.text3 | Die Warteschlange wird abgearbeitet |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:96 | -.refreshTimer.text4 | Abbrechen! |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:101 | -.refreshTimer.text5 | Es werden keine Videos automatisch hinzugefügt |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:102 | -.refreshTimer.text6 | Start! |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:106 | -.refreshTimer.text7 | Videos werden automatisch hinzugefügt |
| C7 | no (dead) | STFU.Executable.AutoUploader/Controls/UploaderControl.cs:107 | -.refreshTimer.text8 | Abbrechen! |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:77 | playlistService.connectToService.text1 | Erfolgreich verbunden |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:108 | playlistService.connectToService.text2 | Verbindung fehlgeschlagen |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:117 | playlistService.connectToService.dialog1 | Bitte einen gültigen Host und Port angeben! |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:361 | playlistService.addTask.dialog1 | Task angelegt |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:361 | playlistService.addTask.dialog2 | Der Task wurde erfolgreich angelegt. |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:394 | playlistService.tasksListView_Double.dialog1 | Task aktualisiert |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.cs:394 | playlistService.tasksListView_Double.dialog2 | Der Task wurde erfolgreich aktualisiert. |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:21 | updateCheck.x.text1 | Es wird nach Updates gesucht.{0}Bitte warten... |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:55 | updateCheck.searchUpdateBgwRunWorkerCompleted.dialog1 | Ein Update auf Version {0} ist nun verfügbar.{1}{2}Soll es heruntergeladen und installiert werden? |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:55 | updateCheck.searchUpdateBgwRunWorkerCompleted.dialog2 | Update verfügbar! |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:81 | updateCheck.downloadUpdateBgw.text1 | Update wird heruntergeladen.{0}Bitte warten... |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:86 | updateCheck.downloadUpdateBgw.text2 | Updater wird extrahiert. Programm startet anschließend neu.{0}Bitte warten... |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:110 | updateCheck.downloadUpdateBgwRunWorkerCompleted.dialog1 | Es gab leider einen Fehler beim Herunterladen des Updates, daher kann es nicht installiert werden. |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.cs:110 | updateCheck.downloadUpdateBgwRunWorkerCompleted.dialog2 | Fehler beim Download! |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:82 | processes.allProcs | Verfügbare Prozesse:  |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:94 | processes.submit | Bestätigen |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:109 | processes.cancel | Abbrechen |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:121 | processes.refresh | Aktualisieren |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:155 | processes.procName | Name |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:160 | processes.procDescription | Beschreibung |
| W10 | yes | STFU.Executable.AutoUploader/Forms/ProcessForm.Designer.cs:175 | processes.title | Prozesse wählen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:116 | main.uploaderNewUploadStarted.desktop1 | Upload wurde gestartet |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:142 | main.job_PropertyChanged.desktop1 | Upload abgeschlossen! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:156 | main.job_PropertyChanged.desktop2 | Upload fehlgeschlagen. |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:211 | main.autoUploader_FileToUploadOccured.desktop1 | Neues Video in der Warteschlange |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:277 | main.connectToYoutube.dialog1 | Der Uploader wurde erfolgreich mit dem Account verbunden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:277 | main.connectToYoutube.dialog2 | Account verbunden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:287 | main.connectToYoutube.dialog3 | Die Verbindung mit dem Account konnte nicht hergestellt werden. Das liegt daran, dass Youtube die Anzahl der Aufrufe, die Programme machen dürfen, beschränkt. Für dieses Programm wurden heute alle Aufrufe ausgeschöpft, daher geht es heute nicht mehr.{0}{1}Bitte versuche es morgen wieder. |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:287 | main.connectToYoutube.dialog4 | Account kann heute nicht verbunden werden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:390 | main.conditionsForStartAreFullfilled.dialog1 | Es wurde keine Verbindung zu einem Account hergestellt. Bitte zuerst bei einem Youtube-Konto anmelden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:390 | main.conditionsForStartAreFullfilled.dialog2 | Kein Account verbunden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:398 | main.conditionsForStartAreFullfilled.dialog3 | Es wurden keine Pfade hinzugefügt, die der Uploader überwachen soll und die auf aktiv gesetzt sind. Er würde deshalb nichts hochladen. Bitte zuerst Pfade hinzufügen. |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:398 | main.conditionsForStartAreFullfilled.dialog4 | Keine Pfade vorhanden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:435 | main.uploaderPropertyChanged.text1 | Die Warteschlange ist gestoppt |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:441 | main.uploaderPropertyChanged.text2 | Die Warteschlange wird abgearbeitet |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:468 | main.renameStart.text1 | Sofort starten! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:475 | main.renameStart.text2 | Abbrechen! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:483 | main.renameStart.text3 | Start! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:489 | main.renameStart.text4 | Abbrechen! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:504 | main.autoUploaderPropertyChanged.text1 | Der AutoUploader ist gestoppt |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:510 | main.autoUploaderPropertyChanged.text2 | Der AutoUploader läuft und fügt gefundene Videos automatisch hinzu |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:532 | main.mainFormFormClosing.dialog1 | Aktuell werden Videos hochgeladen! Das Hochladen wird abgebrochen und kann beim nächsten Start des Programms fortgesetzt werden.{0}{1}Möchtest du das Programm wirklich schließen? |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:532 | main.mainFormFormClosing.dialog2 | Schließen bestätigen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:592 | main.revokeAccess.dialog1 | Die Verbindung zum Youtube-Account wurde erfolgreich getrennt. |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:592 | main.revokeAccess.dialog2 | Verbindung getrennt! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:1042 | main.queueStatus.dialog1 | Es wurde keine Verbindung zu einem Account hergestellt. Bitte zuerst bei einem Youtube-Konto anmelden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:1042 | main.queueStatus.dialog2 | Kein Account verbunden! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:1205 | main.clearVideos.dialog1 | Hiermit wird die Warteschlange vollständig geleert, alle laufenden Uploads werden abgebrochen.{0}{1}Möchtest du das wirklich tun? |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.cs:1205 | main.clearVideos.dialog2 | Warteschlange wirklich leeren? |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.cs:1250 | main.connectToTwitter.dialog1 | Der Uploader wurde erfolgreich mit dem Account verbunden! |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.cs:1250 | main.connectToTwitter.dialog2 | Account verbunden! |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.cs:1257 | main.connectToTwitter.dialog3 | Die Verbindung mit dem Account konnte nicht hergestellt werden. Das liegt daran, dass Youtube die Anzahl der Aufrufe, die Programme machen dürfen, beschränkt. Für dieses Programm wurden heute alle Aufrufe ausgeschöpft, daher geht es heute nicht mehr.{0}{1}Bitte versuche es morgen wieder. |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.cs:1257 | main.connectToTwitter.dialog4 | Account kann heute nicht verbunden werden! |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:273 | templates.addTemplate.tooltip | Neues Template hinzufügen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:289 | templates.moveTemplateUp.tooltip | Markiertes Template um eine Position nach oben verschieben |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:305 | templates.moveTemplateDown.tooltip | Markiertes Template um eine Position nach unten verschieben |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:322 | templates.deleteTemplate.tooltip | Markiertes Template löschen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:338 | templates.clearTemplates | x |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:339 | templates.clearTemplates.tooltip | Alle Templates löschen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:366 | templates.templates | Template |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:382 | templates.duplicateTemplate.tooltip | Erstellt eine Kopie des ausgewählten Templates |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:432 | templates.templateName | Name:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:458 | templates.saveTemplate | Speichern |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:474 | templates.resetTemplate | Verwerfen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:506 | templates.common | Allgemein |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:557 | templates.templateTitle | Titel:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:569 | templates.templateDescription | Beschreibung:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:581 | templates.templateTags | Tags:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:637 | templates.maxTitleLength | Länge Titel: 0 / 100 Zeichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:648 | templates.maxDescriptionLength | Länge Beschreibung: 0 / 5000 Zeichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:659 | templates.maxTagsLength | Länge Tags: 0 / 500 Zeichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:671 | templates.publish | Veröffentlichung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:717 | templates.privacy | Sichtbarkeit:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:730 | templates.publishAt | Video geplant veröffentlichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:741 | templates.privacy.item1 | Öffentlich |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:742 | templates.privacy.item2 | Nicht sichtbar |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:743 | templates.privacy.item3 | Privat |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:767 | templates.publish2 | Veröffentlichungszeiten |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:860 | templates.weekday | Wochentag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:865 | templates.time | Zeit |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:870 | templates.skipDays | Tage überspringen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:887 | templates.moveTimeUp.tooltip | Markierte Zeiten um eine Position nach oben verschieben |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:905 | templates.moveTimeDown.tooltip | Markierte Zeiten um eine Position nach unten verschieben |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:924 | templates.addOneDay.tooltip | Nach Veröffentlichung zu markierten Zeiten einen Tag mehr vor der nächsen Veröffe |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:944 | templates.substractOneDay.tooltip | Nach Veröffentlichung zu markierten Zeiten einen Tag weniger vor der nächsen Verö |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:963 | templates.clearTimes | x |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:964 | templates.clearTimes.tooltip | Alle Zeiten löschen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:983 | templates.deleteTime.tooltip | Markierte Zeiten löschen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1002 | templates.addOneWeek.tooltip | Nach Veröffentlichung zu markierten Zeiten eine Woche mehr vor der nächsen Veröff |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1022 | templates.substractOneWeek.tooltip | Nach Veröffentlichung zu markierten Zeiten eine Woche weniger vor der nächsen Ver |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1036 | templates.addTime | Zeit:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1049 | templates.addTime2 | Hinzufügen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1060 | templates.addWeekday.item1 | Täglich |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1061 | templates.addWeekday.item2 | Montag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1062 | templates.addWeekday.item3 | Dienstag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1063 | templates.addWeekday.item4 | Mittwoch |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1064 | templates.addWeekday.item5 | Donnerstag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1065 | templates.addWeekday.item6 | Freitag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1066 | templates.addWeekday.item7 | Samstag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1067 | templates.addWeekday.item8 | Sonntag |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1097 | templates.addWeekday | Wochentag:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1109 | templates.nextPublishTime | Veröffentlichungsdatum nächstes Video: |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1134 | templates.other | Sonstiges |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1198 | templates.category | Kategorie:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1209 | templates.defaultLanguage | Videosprache:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1220 | templates.license | Lizenzen und Eigentumsrechte:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1232 | templates.isEmbeddable | Einbetten zulassen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1246 | templates.publicStatsViewable | Videostatistik auf der Wiedergabeseite öffentlich sichtbar machen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1286 | templates.license.item1 | Standard-Youtube-Lizenz |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1287 | templates.license.item2 | Creative-Commons - Namensnennung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1304 | templates.thumbnail | Thumbnail:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1345 | templates.notifySubscribers | Im Abofeed veröffentlichen und Abonnenten benachrichtigen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1359 | templates.autoLevels | Helligkeit und Farben automatisch von Youtube verbessern lassen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1373 | templates.stabilize | Bildstabilisierung automatisch von Youtube durchführen lassen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1386 | templates.playlists | Playlists |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1422 | templates.addPlaylistDirectly | Vom Uploader hinzufügen lassen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1456 | templates.addToPlaylist | Nach Upload in Playlist einfügen:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1487 | templates.addPlaylistViaService | Über Playlistservice hinzufügen lassen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1533 | templates.sendToPlaylistservice | Nach Upload an Playlistservice zu diesem Account senden: |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1576 | templates.enterPlaylistIdManually | Playlist-Id oder -Link selbst eingeben: |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1589 | templates.usePlaylistFromAccount | Geladene Playlist verwenden: |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1602 | templates.label5 |      Titel der Playlist (optional): |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1641 | templates.planVideos | Videos planen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1723 | templates.clearFilenames | x |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1752 | templates.varName | Dateiname |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1757 | templates.varContent | Alles ausgefüllt |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1769 | templates.filenames | Dateien: |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1783 | templates.fillFields | Platzhalter ausfüllen:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1837 | templates.columnHeader1 | Feld |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1842 | templates.columnHeader2 | Wert |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1854 | templates.filenameField | Platzhalter:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1867 | templates.filenameValue | Einzufügender Text:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1905 | templates.sendMail | Benachrichtigungen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:1971 | templates.notifications | Benachrichtigungen verwalten:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2021 | templates.label1 | Neues Video gefunden:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2032 | templates.label2 | Video-Upload begonnen:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2043 | templates.label3 | Video erfolgreich hochgeladen:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2054 | templates.label4 | Video-Upload mit Fehler abgebrochen:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2066 | templates.newVideoDN | Desktop-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2080 | templates.uploadFailedDN | Desktop-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2094 | templates.newVideoMN | E-Mail-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2108 | templates.uploadStartedMN | E-Mail-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2122 | templates.uploadFinishedMN | E-Mail-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2136 | templates.uploadFailedMN | E-Mail-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2150 | templates.uploadStartedDN | Desktop-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2164 | templates.uploadFinishedDN | Desktop-Benachrichtigung |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2178 | templates.mailRecipient | E-Mail-Empfänger:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2190 | templates.connectMailNotification | Wenn du mit dem Uploader Mails verschicken möchtest, musst du den Account mit aktiviertem Haken für den Mailversand neu verknüpfen! |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2203 | templates.cSharp | C#-Scripting (Expertenmodus) |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2260 | templates.systemFunctions | Systemfunktionen (read-only) |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2315 | templates.usableVariables | Verwendbare Variablen (read-only) |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2373 | templates.referencedAssemblies | Referenzierte Assemblies |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2431 | templates.preparationScript | Upload-Vorbereitungsskript |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2488 | templates.cleanUpScript | Upload-Nachbereitungsskript |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2547 | templates.editTemplate | Template bearbeiten:  |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2559 | templates.useExpertmode | Expertenmodus anzeigen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2588 | templates.openThumbnail.filter | Alle unterstützten Dateitypen\|*.jpg;*.jpeg;*.png\|JPEG-Dateien\|*.jpg;*.jpeg\|PNG-Dateien\|*.png |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2590 | templates.openThumbnail.title | Bitte wähle das entsprechende Thumbnail aus... |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.Designer.cs:2603 | templates.title | Templates bearbeiten |
| W9 | yes | STFU.Executable.AutoUploader/Forms/ChooseStartTimesForm.Designer.cs:88 | startTimes.start | Start |
| W9 | yes | STFU.Executable.AutoUploader/Forms/ChooseStartTimesForm.Designer.cs:103 | startTimes.cancel | Abbrechen |
| W9 | yes | STFU.Executable.AutoUploader/Forms/ChooseStartTimesForm.Designer.cs:129 | startTimes.title | Veröffentlichungsstartzeiten wählen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:176 | main.currentLoggedIn | Youtube: |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:216 | main.datei | Datei |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:222 | main.beenden | Beenden |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:236 | main.verwalten | Verwalten |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:245 | main.youtubeAccount | Youtube-Account |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:251 | main.verbinden | Anmelden mit Google |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:258 | main.verbindungLösen | Verbindung lösen |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:268 | main.twitterAccount | Twitter-Account |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:275 | main.twitterAccountVerbinden | Verbinden |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:282 | main.twitterAccountVerbindungLösen | Verbindung lösen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:289 | main.templates | Templates |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:296 | main.pfade | Pfade |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:303 | main.playlists | Playlists |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:310 | main.playlistservice | Playlistservice |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:330 | main.hilfe | Hilfe / Support |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:336 | main.neueFunktionen | Neue Funktionen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:343 | main.datenschutzerklärung | Datenschutzerklärung im Browser öffnen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:355 | main.videotutorialPlaylist | Videotutorial-Playlist |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:362 | main.threadImLPF | Thread im LPF |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:369 | main.threadImYTF | Thread im YTF |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:376 | main.discordServer | Discord-Server |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:383 | main.strohiAufTwitter | strohi auf Twitter |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:395 | main.downloadSeite | Download-Seite |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:407 | main.logverzeichnisÖffnen | Logverzeichnis öffnen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:433 | main.uploader | Warteschlange |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:464 | main.groupBox1 | Warteschlange |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:529 | main.queueStatus | Die Warteschlange ist gestoppt |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:543 | main.queueStatus2 | Start! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:544 | main.queueStatus.tooltip | Den Uploader starten oder stoppen - hiermit werden bereits in die Warteschlange h |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:557 | main.finishAction | Am Ende: |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:568 | main.choseProcesses | Programmenden abwarten |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:610 | main.finishAction.item1 | Nichts tun |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:611 | main.finishAction.item2 | Programm schließen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:612 | main.finishAction.item3 | Herunterfahren |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:655 | main.limitUploadSpeed | Uploadgeschwindigkeit pro Job limitieren auf: |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:665 | main.limitUploadSpeed.item1 | kByte/s |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:666 | main.limitUploadSpeed.item2 | MByte/s |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:667 | main.limitUploadSpeed.item3 | GByte/s |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:668 | main.limitUploadSpeed.item4 | TByte/s |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:691 | main.addVideosToQueue.tooltip | Neue Videos manuell hinzufügen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:708 | main.clearVideos | x |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:709 | main.clearVideos.tooltip | Alle Videos aus der Warteschlange entfernen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:723 | main.groupBox2 | Automatischer Videoupload |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:755 | main.autoUploaderState | Der AutoUploader ist gestoppt |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:770 | main.start | Sofort starten! |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:771 | main.start.tooltip | Den Autouploader starten oder stoppen - hiermit werden Videos automatisch in die  |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:787 | main.zeitenFestlegenUndAutouploaderStarten | Zeiten festlegen und Autouploader starten |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:799 | main.paths | Zu überwachende Pfade |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:843 | main.path | Pfad |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:848 | main.filter | Filter |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:853 | main.template | Template |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:858 | main.recursive | Unterverzeichnisse |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:863 | main.hidden | Versteckte |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:868 | main.inactive | Inaktiv |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:872 | main.moveAfterUpload | Verschieben |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:885 | main.archive | Videos, die nicht hochgeladen werden sollen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:951 | main.archiveVideoName | Video |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:956 | main.archiveVideoPath | Pfad |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:971 | main.archiveRemoveJob | Aus Archiv löschen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:986 | main.archiveAdd | Video hinzufügen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:1002 | main.moveBackToQueue | In Warteschlange verschieben |
| W1 | no (Twitter) | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:1015 | main.twitterAccount2 | Twitter: |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:1046 | main.notifyIcon | Strohis Toolset Für Uploads |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:1051 | main.openFile.filter | Alle Dateien\|*.* |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:1053 | main.openFile.title | Videos zum ignorieren hinzufügen |
| W1 | yes | STFU.Executable.AutoUploader/Forms/MainForm.Designer.cs:1066 | main.title | Strohis Toolset Für Uploads - AutoUploader |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:110 | playlistServiceTask.groupBox1 | Pflichtangaben |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:152 | playlistServiceTask.label3 | Playlist-Id oder -Link:  |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:163 | playlistServiceTask.label4 | Video-Id oder -Link:  |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:174 | playlistServiceTask.label5 | Zeitpunkt zum Hinzufügen:  |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:223 | playlistServiceTask.groupBox2 | Optionale Angaben - der Service kann sich diese Daten auch selbst laden |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:261 | playlistServiceTask.label6 | Playlisttitel:  |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:272 | playlistServiceTask.label7 | Videotitel:  |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:306 | playlistServiceTask.label1 | Id des Tasks:  |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:319 | playlistServiceTask.id | <wird automatisch vergeben> |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:332 | playlistServiceTask.cancel | Abbrechen |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:347 | playlistServiceTask.save | Speichern |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:363 | playlistServiceTask.reopenWarning | Dieser Task wurde bereits abgeschlossen!⏎Wenn du ihn speicherst, wird er erneut ausgeführt. |
| W16 | no (design only) | STFU.Executable.AutoUploader/Forms/AddOrUpdateTaskForm.Designer.cs:375 | playlistServiceTask.title | Task hinzufügen oder bearbeiten |
| W7 | yes | STFU.Executable.AutoUploader/Forms/AddPlannedVideoForm.Designer.cs:79 | plannedVideo.filename | Dateiname:  |
| W7 | yes | STFU.Executable.AutoUploader/Forms/AddPlannedVideoForm.Designer.cs:115 | plannedVideo.save | OK |
| W7 | yes | STFU.Executable.AutoUploader/Forms/AddPlannedVideoForm.Designer.cs:131 | plannedVideo.cancel | Abbrechen |
| W7 | yes | STFU.Executable.AutoUploader/Forms/AddPlannedVideoForm.Designer.cs:145 | plannedVideo.title | Video hinzufügen |
| W11 | yes | STFU.Executable.AutoUploader/Forms/RefreshPlaylistsForm.Designer.cs:91 | playlists.refresh | Playlists aktualisieren! |
| W11 | yes | STFU.Executable.AutoUploader/Forms/RefreshPlaylistsForm.Designer.cs:113 | playlists.columnHeader1 | Titel |
| W11 | yes | STFU.Executable.AutoUploader/Forms/RefreshPlaylistsForm.Designer.cs:118 | playlists.columnHeader2 | Id |
| W11 | yes | STFU.Executable.AutoUploader/Forms/RefreshPlaylistsForm.Designer.cs:123 | playlists.columnHeader3 | Erstelldatum |
| W11 | yes | STFU.Executable.AutoUploader/Forms/RefreshPlaylistsForm.Designer.cs:134 | playlists.title | Playlists verwalten |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:203 | templates.deleteTemplate.dialog1 | Möchtest du das ausgewählte Template wirklich löschen? Alle Pfade, die es verwenden, werden auf das Standard-Template umgestellt. |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:203 | templates.deleteTemplate.dialog2 | Wirklich löschen? |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:218 | templates.clearTemplates.dialog1 | Möchtest du wirklich alle Templates löschen? Das Standard-Template kann nicht entfernt werden. Alle Pfade werden auf das Standard-Template umgestellt. |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:218 | templates.clearTemplates.dialog2 | Wirklich löschen? |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:459 | templates.askForSaveIfIsDirty.dialog1 | Das Template wurde bearbeitet. Speichern? |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:459 | templates.askForSaveIfIsDirty.dialog2 | Das Template wurde bearbeitet, aber nicht abgespeichert. Soll es jetzt gespeichert werden? |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:607 | templates.saveTemplate.dialog1 | Änderungen konnten nicht gespeichert werden.{0}Bitte überprüfe folgende Felder: {1}.{2}{3}Darin ist ein Script nicht mit > oder >>> korrekt geschlossen, sodass ein Feld fehlerhaft ist. |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:607 | templates.saveTemplate.dialog2 | Scripts nicht korrekt abgeschlossen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:663 | templates.templateTitleTextboxTextChanged.text1 | Länge Titel: {0} / {1} Zeichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:675 | templates.templateDescriptionTextboxTextChanged.text1 | Länge Beschreibung: {0} / {1} Zeichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:687 | templates.templateTagsTextboxTextChanged.text1 | Länge Tags: {0} / {1} Zeichen |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:1227 | templates.clearFilenames.dialog1 | Willst du wirklich alle geplanten Videos löschen? Dieser Schritt kann nach dem Speichern nicht mehr rückgängig gemacht werden! |
| W6 | yes | STFU.Executable.AutoUploader/Forms/TemplateForm.cs:1227 | templates.clearFilenames.dialog2 | Bitte bestätigen |
| W12 | yes | STFU.Executable.AutoUploader/Forms/ReleaseNotesForm.Designer.cs:78 | releaseNotes.label1 | Neue Funktionen dieser Version: |
| W12 | yes | STFU.Executable.AutoUploader/Forms/ReleaseNotesForm.Designer.cs:106 | releaseNotes.close | Schließen |
| W12 | yes | STFU.Executable.AutoUploader/Forms/ReleaseNotesForm.Designer.cs:119 | releaseNotes.disableNotes | Beim nächsten Start anzeigen |
| W12 | yes | STFU.Executable.AutoUploader/Forms/ReleaseNotesForm.Designer.cs:132 | releaseNotes.title | Neue Funktionen des STFU |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:237 | playlistService.templates | Account |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:285 | playlistService.clearAccounts | x |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:318 | playlistService.accountDetails | Details zum Account |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:363 | playlistService.label1 | ID:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:386 | playlistService.label3 | Kanaltitel:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:398 | playlistService.channelTitle | strohi |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:409 | playlistService.label5 | Kanal-Url:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:422 | playlistService.channelUrl | url |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:434 | playlistService.tasks | Tasks |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:511 | playlistService.filterId | Id ist: |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:522 | playlistService.filterAttemptCount | Anzahl Versuche ist:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:533 | playlistService.filterTaskdateAfter | Taskdatum nach: |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:544 | playlistService.filterMinAttemptCount | Anzahl Versuche mindestens:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:555 | playlistService.filterPlaylistId | Playlist-Id ist:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:566 | playlistService.filterVideoId | Video-Id ist:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:577 | playlistService.sortBy | Sortieren nach:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:588 | playlistService.filterTaskDateBefore | Taskdatum vor:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:599 | playlistService.filterMaxAttemptCount | Anzahl Versuche maximal:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:610 | playlistService.filterPlaylistTitle | Playlisttitel enthält:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:621 | playlistService.filterVideoTitle | Videotitel enthält:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:632 | playlistService.sortOrder | Aufsteigend / Absteigend:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:643 | playlistService.filterTaskState | Taskstatus:  |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:656 | playlistService.search | Suchen! |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:695 | playlistService.showOpenTasks | Offen |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:708 | playlistService.showDoneTasks | Erledigt |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:721 | playlistService.showFailedTasks | Gescheitert |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:810 | playlistService.sortBy.item1 | Id |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:811 | playlistService.sortBy.item2 | Taskdatum |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:812 | playlistService.sortBy.item3 | Anzahl Versuche |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:813 | playlistService.sortBy.item4 | Playlist-Id |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:814 | playlistService.sortBy.item5 | Playlisttitel |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:815 | playlistService.sortBy.item6 | Video-Id |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:816 | playlistService.sortBy.item7 | Videotitel |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:817 | playlistService.sortBy.item8 | Taskstatus |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:831 | playlistService.sortOrder.item1 | Aufsteigend |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:832 | playlistService.sortOrder.item2 | Absteigend |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:894 | playlistService.columnHeader2 | Id |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:899 | playlistService.columnHeader3 | Playlisttitel |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:904 | playlistService.columnHeader4 | Videotitel |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:909 | playlistService.columnHeader5 | Taskdatum |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:914 | playlistService.columnHeader6 | Taskstatus |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:919 | playlistService.columnHeader7 | Anzahl Versuche |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:968 | playlistService.clearTasks | x |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1025 | playlistService.host | Host: |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1036 | playlistService.port | Port: |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1060 | playlistService.connectService | Verbinden |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1078 | playlistService.connectionStatus | Bitte verbinden! |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1090 | playlistService.username | Benutzer (optional): |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1123 | playlistService.password | Passwort (optional): |
| W15 | no (design only) | STFU.Executable.AutoUploader/Forms/PlaylistServiceForm.Designer.cs:1134 | playlistService.title | Strohis Playlistservice verbinden und verwalten |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.Designer.cs:84 | updateCheck.status | Es wird nach Updates gesucht.⏎Bitte warten... |
| W13 | yes | STFU.Executable.AutoUploader/Forms/UpdateForm.Designer.cs:112 | updateCheck.title | Suche nach Updates... |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.cs:336 | paths.markAsRead.dialog1 | Die Videos, die durch diesen Pfad gefunden werden können und nicht schon in der Warteschlange sind, wurden erfolgreich als bereits hochgeladen markiert. Dazu wurden sie ins Archiv aufgenommen. Der Autouploader wird sie nun nicht mehr finden. Um das zu ändern, einfach die Videodatei wieder aus dem Archiv löschen. |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.cs:336 | paths.markAsRead.dialog2 | Videos erfolgreich als hochgeladen markiert |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:154 | paths.path | Pfad |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:159 | paths.filter | Filter |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:164 | paths.template | Template |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:169 | paths.recursive | Unterverzeichnisse |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:174 | paths.hidden | Versteckte |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:179 | paths.inactive | Inaktiv |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:183 | paths.moveAfterUpload | Verschieben |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:199 | paths.addPath.tooltip | Fügt einen neuen Pfad hinzu |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:215 | paths.movePathUp.tooltip | Schiebt den markierten Pfad um eine Stelle nach oben |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:231 | paths.movePathDown.tooltip | Schiebt den markierten Pfad um eine Stelle nach unten |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:248 | paths.deletePath.tooltip | Löscht den markierten Pfad |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:264 | paths.clear | x |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:265 | paths.clear.tooltip | Löscht alle Pfade |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:283 | paths.editPath | Pfad bearbeiten |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:354 | paths.addPath.tooltip2 | Der zu überwachende Pfad |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:365 | paths.label2 | Pfad:  |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:376 | paths.selectPath | Pfad wählen |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:389 | paths.label3 | Dateifilter:  |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:400 | paths.addFilter.tooltip | Hier kannst du einstellen, nach welchen Kriterien die Videos gesucht werden solle |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:413 | paths.save | Speichern |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:428 | paths.selectedTemplate.tooltip | Das Template, dass auf gefundene Videodateien unterhalb dieses Pfades angewandt w |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:440 | paths.label4 | Template:  |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:451 | paths.deactivate | Inaktiv |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:452 | paths.deactivate.tooltip | Wenn diese Option gewählt wird, wird der Pfad deaktiviert. Er wird bis zum Entfer |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:465 | paths.recursive2 | Unterverzeichnisse |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:466 | paths.recursive.tooltip | Wenn diese Option gewählt wird, werden alle unter dem Verzeichnis liegenden Ordne |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:480 | paths.hidden2 | Versteckte Ordner |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:481 | paths.hidden.tooltip | Wenn diese Option gewählt wird, werden auch versteckte Unterordner durchsucht. |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:495 | paths.markAsRead | Alle Videos als hochgeladen markieren |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:509 | paths.moveAfterUpload2 | Nach Upload verschieben:  |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:534 | paths.moveAfterUpload3 | Zielordner wählen |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:550 | paths.cancel | Abbrechen |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:564 | paths.label5 | Reihenfolge hinzugefügte Videos: |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:573 | paths.searchOrder.item1 | Dateiname (aufsteigend) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:574 | paths.searchOrder.item2 | Dateiname (absteigend) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:575 | paths.searchOrder.item3 | Erstelldatum (ältestes Video zuerst) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:576 | paths.searchOrder.item4 | Erstelldatum (neustes Video zuerst) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:577 | paths.searchOrder.item5 | Änderungsdatum (ältestes Video zuerst) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:578 | paths.searchOrder.item6 | Änderungsdatum (neustes Video zuerst) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:579 | paths.searchOrder.item7 | Dateigröße (kleinstes Video zuerst) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:580 | paths.searchOrder.item8 | Dateigröße (größtes Video zuerst) |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:597 | paths.label1 | Eingestellte Pfade: |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:601 | paths.folderBrowser.description | Bitte wähle den Ordner aus, in dem sich die Videos befinden, die du hochladen möchtest. |
| W8 | yes | STFU.Executable.AutoUploader/Forms/PathForm.Designer.cs:621 | paths.title | Pfade bearbeiten |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:25 | updater.extractUpdate.text1 | Lösche altes Sicherungsverzeichnis.{0}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:33 | updater.extractUpdate.text2 | Erstelle neues Sicherungsverzeichnis.{0}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:37 | updater.extractUpdate.text3 | Sicherungkopie der alten Anwendung wird in den Ordner 'stfu.old' verschoben.{0}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:45 | updater.extractUpdate.text4 | Sichere Ordner {0}.{1}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:62 | updater.extractUpdate.text5 | Sichere Datei {0}.{1}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:67 | updater.extractUpdate.text6 | Installiere neue Version.{0}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:70 | updater.extractUpdate.text7 | Lösche Installationsdateien.{0}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:96 | updater.extractNewVersion.text1 | Installiere Datei {0} in den Ordner {1}.{2}Bitte Warten... |
| W14 | per A9 | STFU.Executable.Updater/Updater.cs:161 | updater.directoryCopy.text1 | Konnte Datei nicht extrahieren...{0}Versuche es gleich erneut... |
| W14 | per A9 | STFU.Executable.Updater/UpdateForm.Designer.cs:106 | updater.title | Installiere neue Version... |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:154 | videoDetails.mainSettings | Allgemeine Einstellungen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:219 | videoDetails.title | Titel: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:231 | videoDetails.description | Beschreibung: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:243 | videoDetails.tags | Tags: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:254 | videoDetails.thumbnail | Thumbnail: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:265 | videoDetails.privacy | Sichtbarkeit: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:357 | videoDetails.publishAt | Video geplant veröffentlichen:  |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:369 | videoDetails.privacy.item1 | Öffentlich |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:370 | videoDetails.privacy.item2 | Nicht gelistet |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:371 | videoDetails.privacy.item3 | Privat |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:388 | videoDetails.titleCharacterCount | Zeichen vergeben: 0 von 100. Übrig: 100 Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:399 | videoDetails.descriptionCharacterCount | Zeichen vergeben: 0 von 100. Übrig: 100 Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:410 | videoDetails.tagsCharacterCount | Zeichen vergeben: 0 von 100. Übrig: 100 Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:424 | videoDetails.otherSettings | Weitere Einstellungen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:477 | videoDetails.license.item1 | Standard-Youtube-Lizenz |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:478 | videoDetails.license.item2 | Creative-Commons - Namensnennung |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:495 | videoDetails.license | Lizenzen und Eigentumsrechte:  |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:507 | videoDetails.isEmbeddable | Einbetten zulassen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:521 | videoDetails.publicStatsViewable | Videostatistik auf der Wiedergabeseite öffentlich sichtbar machen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:534 | videoDetails.defaultLanguage | Videosprache:  |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:545 | videoDetails.category | Kategorie:  |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:583 | videoDetails.autoLevels | Helligkeit und Farben automatisch von Youtube verbessern lassen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:598 | videoDetails.stabilize | Bildstabilisierung automatisch von Youtube durchführen lassen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:613 | videoDetails.notifySubscribers | Im Abofeed veröffentlichen und Abonnenten benachrichtigen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:620 | videoDetails.selectThumbnail.filter | Bild-Dateien\|*.png;*.jpg;*.jpeg;*.webp;*.bmp\|Alle Dateien\|*.* |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:621 | videoDetails.selectThumbnail.title | Bitte Thumbnail auswählen... |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:644 | videoDetails.general | Allgemeine Daten |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:655 | videoDetails.notifications | Benachrichtigungen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:693 | videoDetails.desktopNotifications | Desktop-Benachrichtigungen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:731 | videoDetails.desktopNotificationVideoFound | Video zur Warteschlange hinzugefügt |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:743 | videoDetails.desktopNotificationUploadStarted | Upload gestartet |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:755 | videoDetails.desktopNotificationUploadSuccesful | Upload erfolgreich beendet |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:767 | videoDetails.desktopNotificationUploadFailed | Fehler beim Upload |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:782 | videoDetails.mailNotifications | E-Mail-Benachrichtigungen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:824 | videoDetails.mailNotificationVideoFound | Video zur Warteschlange hinzugefügt |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:836 | videoDetails.mailNotificationUploadStarted | Upload gestartet |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:848 | videoDetails.mailNotificationUploadSuccesful | Upload erfolgreich beendet |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:860 | videoDetails.mailNotificationUploadFailed | Fehler beim Upload |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:895 | videoDetails.label3 | E-Mail-Adresse:  |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:914 | videoDetails.mailNofiticationWarning | Wenn du mit dem Uploader Mails verschicken möchtest, musst du den Account mit aktiviertem Haken für den Mailversand neu verknüpfen! |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:925 | videoDetails.playlists | Playlists |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:961 | videoDetails.addPlaylistDirectly | Vom Uploader hinzufügen lassen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:994 | videoDetails.addToPlaylist | Nach Upload zur Playlist hinzufügen: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:1024 | videoDetails.addPlaylistViaService | Über Playlistservice hinzufügen lassen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:1070 | videoDetails.sendToPlaylistservice | Nach Upload an Playlistservice zu diesem Account senden: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:1112 | videoDetails.enterPlaylistIdManually | Playlist-Id oder -Link selbst eingeben: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:1127 | videoDetails.usePlaylistFromAccount | Geladene Playlist verwenden: |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.Designer.cs:1140 | videoDetails.label5 |      Titel der Playlist (optional): |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:195 | videoDetails.refreshView.text1 | Zeichen vergeben: {0} von {1}. Übrig: {2} Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:199 | videoDetails.refreshView.text2 | Zeichen vergeben: {0} von {1}. Übrig: {2} Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:231 | videoDetails.titleTextbox_TextChanged.text1 | Zeichen vergeben: {0} von {1}. Übrig: {2} Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:240 | videoDetails.descriptionTextbox_TextChanged.text1 | Zeichen vergeben: {0} von {1}. Übrig: {2} Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:270 | videoDetails.refreshTagsCharacterCount.text1 | Zeichen vergeben: {0} von {1}. Übrig: {2} Zeichen |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:276 | videoDetails.refreshTagsCharacterCount.text2 | {0}Folgende Tags überschreiten die Maximallänge von {1} Zeichen: {2} |
| C3 | yes | STFU.Lib.GUI/Controls/EditVideoGrid.cs:279 | videoDetails.refreshTagsCharacterCount.text3 | {0}Zeichen vergeben (nur gültige Tags): {1} von {2}. Übrig: {3} Zeichen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:109 | uploadItem.uploadTitle | Titel⏎zweizeilig |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:122 | uploadItem.uploadState | Uploadstatus⏎Zweite Zeile |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:136 | uploadItem.actions | Aktionen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:175 | uploadItem.starten | Starten |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:183 | uploadItem.pausieren | Pausieren |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:191 | uploadItem.fortsetzen | Fortsetzen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:199 | uploadItem.überspringen | Überspringen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:207 | uploadItem.abbrechen | Abbrechen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:219 | uploadItem.detailsBearbeiten | Details bearbeiten |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:226 | uploadItem.nachObenSchieben | Nach oben schieben |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:233 | uploadItem.nachUntenSchieben | Nach unten schieben |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:245 | uploadItem.löschen | Aus der Liste entfernen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.Designer.cs:257 | uploadItem.zurücksetzen | Zurücksetzen |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:165 | uploadItem.onJobPropertyChanged.dialog1 | Youtube hat den Upload weiterer Videos vorerst abgelehnt, da für diesen Account in den letzten Stunden zu viele Videos hochgeladen wurden.{0}{1}In der Regel sollte der Upload bald wieder klappen.{2}Versuche es am besten in ungefähr einer bis ein paar Stunden noch mal.{3}Solltest du nicht so lange warten wollen, wirst du auf die von Youtube angebotene Upload-Seite im Internet oder auf ein anderes Upload-Programm ausweichen müssen.{4}{5}Es handelt sich hierbei nicht um einen Fehler des Programms. Der Upload wird von Youtube direkt abgelehnt. |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:165 | uploadItem.onJobPropertyChanged.dialog2 | Weitere Videos abgelehnt |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:172 | uploadItem.onJobPropertyChanged.text1 | Upload wird übersprungen... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:173 | uploadItem.onJobPropertyChanged.text2 | {0} (wird übersprungen) |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:198 | uploadItem.refreshControl.text1 | Upload wird gestartet... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:203 | uploadItem.refreshControl.text2 | Es gab einen Fehler beim Upload. |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:208 | uploadItem.refreshControl.text3 | Upload wurde abgebrochen. |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:213 | uploadItem.refreshControl.text4 | Upload ist pausiert... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:218 | uploadItem.refreshControl.text5 | Upload wurde erfolgreich abgeschlossen. |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:223 | uploadItem.refreshControl.text6 | Upload wurde unerwartet unterbrochen (z. B. fehlende Internetverbindung). |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:223 | uploadItem.refreshControl.text7 | Warte 01:30 Minuten und versuche es dann erneut... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:230 | uploadItem.refreshControl.text8 | Der Uploader darf von Youtube aus heute nicht weiter Videos hochladen. |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:230 | uploadItem.refreshControl.text9 | Warte bis morgen (24:00:00 Stunden) und versuche es dann erneut... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:242 | uploadItem.refreshControl.text10 | Upload wird übersprungen... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:243 | uploadItem.refreshControl.text11 | {0} (wird übersprungen) |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:269 | uploadItem.refreshTitle.text1 | {0} (wird übersprungen) |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:340 | uploadItem.pausieren.text1 | Upload wird pausiert... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:353 | uploadItem.abbrechen.text1 | Upload wird abgebrochen... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:402 | uploadItem.refreshUploadBrokenTimer.text1 | Der Uploader darf von Youtube aus heute nicht weiter Videos hochladen. |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:402 | uploadItem.refreshUploadBrokenTimer.text2 | Warte bis morgen ({0} Stunden) und versuche es dann erneut... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:406 | uploadItem.refreshUploadBrokenTimer.text3 | Upload wurde unerwartet unterbrochen (z. B. fehlende Internetverbindung). |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:406 | uploadItem.refreshUploadBrokenTimer.text4 | Warte {0} Minuten und versuche es dann erneut... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:420 | uploadItem.refreshJobControl.text1 | Editiere das Video... |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:424 | uploadItem.refreshJobControl.text2 | Lade {0} hoch: {1} % |
| C2 | yes | STFU.Lib.GUI/Controls/Queue/JobControl.cs:426 | uploadItem.refreshJobControl.text3 | Bisher benötigt: {0}, verbleibende Zeit: {1}, Geschwindigkeit: {2} |
| W5 | yes | STFU.Lib.GUI/Forms/EditVideoForm.Designer.cs:85 | editVideo.submit | Übernehmen |
| W5 | yes | STFU.Lib.GUI/Forms/EditVideoForm.Designer.cs:101 | editVideo.cancel | Abbrechen |
| W5 | yes | STFU.Lib.GUI/Forms/EditVideoForm.Designer.cs:116 | editVideo.title | Hochzuladendes Video bearbeiten |
| W2 | yes | STFU.Lib.GUI/Forms/AddYoutubeAccountForm.designer.cs:56 | signIn.useExternal | Anmeldung über einen externen Browser |
| W2 | yes | STFU.Lib.GUI/Forms/AddYoutubeAccountForm.designer.cs:100 | signIn.useExternalDesc | Folgenden Link öffnen:  |
| W2 | yes | STFU.Lib.GUI/Forms/AddYoutubeAccountForm.designer.cs:127 | signIn.useExternal2 | Anmelden mit Google (Link im Browser öffnen) |
| W2 | yes | STFU.Lib.GUI/Forms/AddYoutubeAccountForm.designer.cs:152 | signIn.allowMailing | Mailversand aktivieren (=> NUR Mailversand, Postfach NICHT lesbar) |
| W2 | yes | STFU.Lib.GUI/Forms/AddYoutubeAccountForm.designer.cs:171 | signIn.title | Youtube-Account anmelden |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:156 | addVideos.dateiName | Dateiname |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:236 | addVideos.clearVideos | x |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:252 | addVideos.insertTemplates | T |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:278 | addVideos.accept | Hinzufügen |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:293 | addVideos.cancel | Abbrechen |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:309 | addVideos.addVideos.filter | Alle Dateien\|*.* |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:311 | addVideos.addVideos.title | Bitte die Videos zum Hinzufügen auswählen. |
| W3 | yes | STFU.Lib.GUI/Forms/AddVideosForm.Designer.cs:321 | addVideos.title | Videos in die Warteschlange einreihen |
| W4 | yes | STFU.Lib.GUI/Forms/SelectTemplateDialog.Designer.cs:79 | selectTemplate.explanation | Bitte wähle ein Template aus, das in die ausgewählten Videos eingefügt werden soll. |
| W4 | yes | STFU.Lib.GUI/Forms/SelectTemplateDialog.Designer.cs:105 | selectTemplate.save | Einspielen |
| W4 | yes | STFU.Lib.GUI/Forms/SelectTemplateDialog.Designer.cs:121 | selectTemplate.cancel | Abbrechen |
| W4 | yes | STFU.Lib.GUI/Forms/SelectTemplateDialog.Designer.cs:137 | selectTemplate.title | Template zum Einspielen auswählen |
| mail | yes | STFU.Lib.Youtube/YoutubeUploader.cs:207 | mail.found.subject | Wartet: '{0}' ist in der Warteschlange! |
| mail | yes | STFU.Lib.Youtube/YoutubeUploader.cs:378 | mail.started.subject | Start: '{0}' wird jetzt hochgeladen! |
| mail | yes | STFU.Lib.Youtube/YoutubeUploader.cs:441 | mail.finished.subject | Erfolg: '{0}' wurde erfolgreich hochgeladen! |
| mail | yes | STFU.Lib.Youtube/YoutubeUploader.cs:449 | mail.failed.subject | Fehler: '{0}' konnte nicht hochgeladen werden |
