Attribute VB_Name = "CreatureServiceTests"
Option Compare Database
Option Explicit
Option Private Module

'@TestModule
'@Folder("Tests")

Private Assert As Object

'@ModuleInitialize
Private Sub ModuleInitialize()
    Set Assert = CreateObject("Rubberduck.AssertClass")
End Sub

'@TestMethod("Stable")
Public Sub should_save_creature_to_the_stable()
    Dim service As CreatureService
    Dim saved As Creature
    Dim walking_speed As Integer
    Set service = New CreatureService
    service.Init New PersistedCreatures
    Set saved = CreatureFacade.Create
    walking_speed = saved.Speeds(1).FeetPerRound
    Assert.AreEqual 30, walking_speed
    Assert.IsNotNothing service.Find(saved.Id)
End Sub
