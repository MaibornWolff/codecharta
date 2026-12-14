Attribute VB_Name = "modStable"
Option Explicit

Public Function HerdTitle() As String
    HerdTitle = "Herd of " & CountCentaurs()
End Function

Public Function CountCentaurs() As Long
    CountCentaurs = 3
End Function

Public Sub OpenStable()
    DoCmd.OpenForm "frmStable"
End Sub

Public Sub ShowStableHerd()
    Form_frmStable.ShowHerd
End Sub
