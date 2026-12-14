VERSION 1.0 CLASS
BEGIN
  MultiUse = -1  'True
END
Attribute VB_Name = "Form_frmPaddock"
Attribute VB_GlobalNameSpace = False
Option Compare Database

Private Sub Form_Load()
    Me.Caption = modStable.CountCentaurs()
End Sub
