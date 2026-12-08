namespace PixelArduino;

partial class PixelMatrix
{
    /// <summary>
    ///  Required designer variable.
    /// </summary>
    private System.ComponentModel.IContainer components = null;

    /// <summary>
    ///  Clean up any resources being used.
    /// </summary>
    /// <param name="disposing">true if managed resources should be disposed; otherwise, false.</param>
    protected override void Dispose(bool disposing)
    {
        if (disposing && (components != null))
        {
            components.Dispose();
        }

        base.Dispose(disposing);
    }

    #region Windows Form Designer generated code

    /// <summary>
    /// Required method for Designer support - do not modify
    /// the contents of this method with the code editor.
    /// </summary>
    private void InitializeComponent()
    {
        panel1 = new System.Windows.Forms.Panel();
        button1 = new System.Windows.Forms.Button();
        button2 = new System.Windows.Forms.Button();
        button3 = new System.Windows.Forms.Button();
        whiteButton = new System.Windows.Forms.Button();
        blackButton = new System.Windows.Forms.Button();
        pipetteButton = new System.Windows.Forms.Button();
        openGif = new System.Windows.Forms.OpenFileDialog();
        addGif = new System.Windows.Forms.Button();
        addPicture = new System.Windows.Forms.Button();
        openPicture = new System.Windows.Forms.OpenFileDialog();
        SuspendLayout();
        // 
        // panel1
        // 
        panel1.BackColor = System.Drawing.Color.Black;
        panel1.BorderStyle = System.Windows.Forms.BorderStyle.FixedSingle;
        panel1.Location = new System.Drawing.Point(39, 24);
        panel1.Name = "panel1";
        panel1.Size = new System.Drawing.Size(400, 400);
        panel1.TabIndex = 0;
        // 
        // button1
        // 
        button1.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        button1.Location = new System.Drawing.Point(460, 363);
        button1.Name = "button1";
        button1.Size = new System.Drawing.Size(124, 35);
        button1.TabIndex = 1;
        button1.Text = "Send";
        button1.UseVisualStyleBackColor = true;
        // 
        // button2
        // 
        button2.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        button2.Location = new System.Drawing.Point(460, 404);
        button2.Name = "button2";
        button2.Size = new System.Drawing.Size(124, 37);
        button2.TabIndex = 2;
        button2.Text = "Clear";
        button2.UseVisualStyleBackColor = true;
        // 
        // button3
        // 
        button3.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        button3.Location = new System.Drawing.Point(628, 363);
        button3.Name = "button3";
        button3.Size = new System.Drawing.Size(124, 37);
        button3.TabIndex = 3;
        button3.Text = "Add Frame";
        button3.UseVisualStyleBackColor = true;
        // 
        // whiteButton
        // 
        whiteButton.FlatAppearance.BorderColor = System.Drawing.Color.Black;
        whiteButton.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        whiteButton.Location = new System.Drawing.Point(485, 291);
        whiteButton.Name = "whiteButton";
        whiteButton.Size = new System.Drawing.Size(55, 37);
        whiteButton.TabIndex = 4;
        whiteButton.UseVisualStyleBackColor = true;
        // 
        // blackButton
        // 
        blackButton.BackColor = System.Drawing.Color.Black;
        blackButton.FlatAppearance.BorderColor = System.Drawing.Color.Black;
        blackButton.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        blackButton.Location = new System.Drawing.Point(697, 291);
        blackButton.Name = "blackButton";
        blackButton.Size = new System.Drawing.Size(55, 37);
        blackButton.TabIndex = 5;
        blackButton.UseVisualStyleBackColor = false;
        // 
        // pipetteButton
        // 
        pipetteButton.FlatAppearance.BorderColor = System.Drawing.Color.Black;
        pipetteButton.Font = new System.Drawing.Font("Segoe UI", 14F);
        pipetteButton.Location = new System.Drawing.Point(591, 291);
        pipetteButton.Name = "pipetteButton";
        pipetteButton.Size = new System.Drawing.Size(55, 37);
        pipetteButton.TabIndex = 6;
        pipetteButton.Text = "Pip";
        pipetteButton.UseVisualStyleBackColor = true;
        // 
        // openGif
        // 
        openGif.FileName = "openFileDialog1";
        openGif.Filter = "GIFs |*gif";
        openGif.InitialDirectory = "C:\\Users\\Ivan\\Pictures";
        openGif.RestoreDirectory = true;
        // 
        // addGif
        // 
        addGif.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        addGif.Location = new System.Drawing.Point(689, 406);
        addGif.Name = "addGif";
        addGif.Size = new System.Drawing.Size(63, 37);
        addGif.TabIndex = 7;
        addGif.Text = "GIF";
        addGif.UseVisualStyleBackColor = true;
        // 
        // addPicture
        // 
        addPicture.Font = new System.Drawing.Font("Segoe UI", 14F, System.Drawing.FontStyle.Bold);
        addPicture.Location = new System.Drawing.Point(628, 406);
        addPicture.Name = "addPicture";
        addPicture.Size = new System.Drawing.Size(63, 37);
        addPicture.TabIndex = 8;
        addPicture.Text = "Picture";
        addPicture.UseVisualStyleBackColor = true;
        // 
        // openPicture
        // 
        openPicture.FileName = "openPicture";
        openPicture.InitialDirectory = "C:\\Users\\Ivan\\Pictures";
        openPicture.RestoreDirectory = true;
        // 
        // PixelArduino
        // 
        AutoScaleDimensions = new System.Drawing.SizeF(7F, 15F);
        AutoScaleMode = System.Windows.Forms.AutoScaleMode.Font;
        ClientSize = new System.Drawing.Size(800, 450);
        Controls.Add(addPicture);
        Controls.Add(addGif);
        Controls.Add(pipetteButton);
        Controls.Add(blackButton);
        Controls.Add(whiteButton);
        Controls.Add(button3);
        Controls.Add(button2);
        Controls.Add(button1);
        Controls.Add(panel1);
        Text = "Form1";
        ResumeLayout(false);
    }

    private System.Windows.Forms.OpenFileDialog openPicture;

    private System.Windows.Forms.Button addPicture;

    private System.Windows.Forms.Button addGif;

    private System.Windows.Forms.OpenFileDialog openGif;

    private System.Windows.Forms.Button pipetteButton;

    private System.Windows.Forms.Button blackButton;

    private System.Windows.Forms.Button whiteButton;

    private System.Windows.Forms.Button button3;

    private System.Windows.Forms.Button button2;

    private System.Windows.Forms.Button button1;

    private System.Windows.Forms.Panel panel1;

    #endregion
}