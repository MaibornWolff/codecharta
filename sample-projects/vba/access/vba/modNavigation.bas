Attribute VB_Name = "modNavigation"
Option Compare Database
Option Explicit

Public Sub OpenBestiary()
    If CurrentProject.AllForms("frmCreature").IsLoaded Then DoCmd.Close acForm, "frmCreature"
    DoCmd.OpenReport "rptBestiary", acViewPreview
End Sub

Public Sub OpenCreature(ByVal creatureId As String)
    DoCmd.OpenForm "frmCreature", WhereCondition:="Id = '" & creatureId & "'"
    Forms!frmCreature!txtName.SetFocus
End Sub

Public Function RollInitiativeForAll() As Integer
    Dim stable As Long
    stable = DCount("*", "qryCentaurStable")
    RollInitiativeForAll = stable * Application.Run("modDice.RollD20")
    DoCmd.RunMacro "mcrStable.OpenStable"
End Function

Public Function InitiativeBonus() As Integer
    InitiativeBonus = Eval("RollD20() + 2")
End Function

Public Sub ExportHoard()
    DoCmd.OutputTo acOutputQuery, "qryTreasureHoard", acFormatXLSX
End Sub
