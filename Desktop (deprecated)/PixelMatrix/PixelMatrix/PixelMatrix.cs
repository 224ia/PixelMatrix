using System.Drawing.Imaging;
using MechanikaDesign.WinForms.UI.ColorPicker;
using System.IO.Ports;
using System.Net.Sockets;

namespace PixelArduino;

public partial class PixelMatrix : Form
{
    private const int PixelCount = 16;
    private readonly int _pixelSize;

    private readonly ColorWheel _wheel;

    private readonly SolidBrush _brush;

    private readonly Graphics _panelGraphics;

    private int _prevX;
    private int _prevY;

    private bool _isDown;

    private readonly byte[] _data = new byte[PixelCount * PixelCount * 3];

    private readonly List<byte[]> _frames = [];

    private bool _isPipette;
    
    public PixelMatrix()
    {
        InitializeComponent();

        Array.Fill<byte>(_data, 0);
        
        _brush = new SolidBrush(Color.White);
        
        _wheel = new ColorWheel
        {
            Location = new Point(500, 20),
            Size = new Size(250, 250)
        };
        _wheel.ColorChanged += (_, _) => _brush.Color = _wheel.Color;
        Controls.Add(_wheel);

        _pixelSize = panel1.Size.Height / PixelCount;

        _panelGraphics = panel1.CreateGraphics();
        
        panel1.MouseDown += async (_, e) =>
        {
            _isDown = true;
            _prevX = -1;
            _prevY = -1;
            await PaintPanel(e.Location);
        };
        panel1.MouseUp += (_, _) => _isDown = false;
        panel1.MouseMove += async (_, e) => await PaintPanel(e.Location);
        
        blackButton.Click += (_, _) => _brush.Color = Color.Black;
        whiteButton.Click += (_, _) => _brush.Color = Color.White;

        button1.Click += async (_, _) =>
        {
            if (_frames.Count > 0) await SendAnimation();
            else await SendImage();
        };

        button2.Click += async (_, _) =>
        {
            Array.Fill<byte>(_data, 0);
            _panelGraphics.Clear(Color.Black);
            _frames.Clear();
            await SendImage();
        };

        button3.Click += async (_, _) =>
        {
            var data = new byte[PixelCount * PixelCount * 3];
            Array.Copy(_data, data, _data.Length);
            _frames.Add(data);
            // Array.Fill<byte>(_data, 0);
            // _panelGraphics.Clear(Color.Black);
            await SendImage();
        };

        pipetteButton.Click += (_, _) =>
        {
            _isPipette = !_isPipette;
            pipetteButton.Text = _isPipette ? "PIP" : "pip";
        };
        
        addPicture.Click += async (_, _) =>
        {
            if (openPicture.ShowDialog() != DialogResult.OK) return;

            var dir = openPicture.FileName;
            var picture = Image.FromFile(dir);
            
            var frame = new Bitmap(picture);
            if (frame.Width != frame.Height) return;

            var k = frame.Width / 16;
            
            for (var y = 0; y < frame.Height / k; y++)
            {
                for (var x = 0; x < frame.Width / k; x++)
                {
                    var color = frame.GetPixel(x * k, y * k);
                    
                    var x1 = y % 2 == 1 ? x : PixelCount - x - 1;
                    var ind = (y * PixelCount + x1) * 3;
                    _data[ind++] = color.R;
                    _data[ind++] = color.G;
                    _data[ind] = color.B;
                }
            }
            _panelGraphics.DrawImage(picture, 0, 0, panel1.Width, panel1.Height);

            await SendImage();
        };

        addGif.Click += async (_, _) =>
        {
            if (openGif.ShowDialog() != DialogResult.OK) return;

            var dir = openGif.FileName;
            var gif = Image.FromFile(dir);
            var dimension = new FrameDimension(gif.FrameDimensionsList[0]);
            var frameCount = gif.GetFrameCount(dimension);
            _frames.Clear();
            for (var i = 0; i < frameCount; i++)
            {
                var data = new byte[PixelCount * PixelCount * 3];
                gif.SelectActiveFrame(dimension, i);
                var frame = new Bitmap(gif);
                if (frame.Width != frame.Height) return;

                var k = frame.Width / 16;
                
                for (var y = 0; y < frame.Height / k; y++)
                {
                    for (var x = 0; x < frame.Width / k; x++)
                    {
                        var color = frame.GetPixel(x * k, y * k);
                        
                        var x1 = y % 2 == 1 ? x : PixelCount - x - 1;
                        var ind = (y * PixelCount + x1) * 3;

                        if (color is { R: > 220, G: > 220, B: > 220 })
                        {
                            color = Color.Black;
                        }
                        
                        data[ind++] = color.R;
                        data[ind++] = color.G;
                        data[ind] = color.B;
                    }
                }
                _frames.Add(data);
            }

            await SendAnimation();
        };
    }

    private async Task SendCommand(byte type, byte[] payload)
    {
        using var client = new TcpClient();
        client.NoDelay = true;

        await client.ConnectAsync("192.168.50.30", 5000);

        await using var stream = client.GetStream();

        var packet = new byte[5 + payload.Length];

        packet[0] = type;
        BitConverter.GetBytes(payload.Length).CopyTo(packet, 1);
        payload.CopyTo(packet, 5);

        await stream.WriteAsync(packet);
    }

    private async Task PaintPanel(Point mousePos)
    {
        if (!_isDown) return;
        
        var x = mousePos.X / _pixelSize;
        var y = mousePos.Y / _pixelSize; 
        
        if (x == _prevX && y == _prevY) return;
        if (x < 0 || x >= PixelCount || y < 0 || y >= PixelCount) return;

        _prevX = x;
        _prevY = y;

        if (_isPipette)
        {
            var x1 = y % 2 == 1 ? x : PixelCount - x - 1;
            var i = (y * PixelCount + x1) * 3;
            
            var color = Color.FromArgb(_data[i], _data[i + 1], _data[i + 2]);
            _brush.Color = color;
            
            _isPipette = false;
            pipetteButton.Text = "pip";
            
            _isDown = false;
        }
        else
        {
            _panelGraphics.FillRectangle(_brush, x * _pixelSize, y * _pixelSize, _pixelSize, _pixelSize);

            var x1 = y % 2 == 1 ? x : PixelCount - x - 1;
            var i = (y * PixelCount + x1) * 3;

            var color = _brush.Color;
            
            _data[i++] = color.R;
            _data[i++] = color.G;
            _data[i] = color.B;

            await SendImage();

            // var payload = new byte[5];
            // payload[0] = (byte) x1;
            // payload[1] = (byte) y;
            // payload[2] = color.R;
            // payload[3] = color.G;
            // payload[4] = color.B;
            //
            // await SendCommand(0, payload);
        }
    }

    private async Task SendAnimation()
    {
        while (_frames.Count > 0)
        {
            foreach (var frame in _frames)
            {
                await SendImage(frame);
                await Task.Delay(100);
            }
        }
    }

    private async Task SendImage(byte[]? data = null)
    {
        // using var serial = new SerialPort("COM4", 115200);
        // serial.Open();
        // Thread.Sleep(2000);
        // serial.Write(_data, 0, _data.Length);
        // serial.Close();

        using var client = new TcpClient();
        await client.ConnectAsync("192.168.50.30", 5000);

        await using var stream = client.GetStream();
        
        await stream.WriteAsync(data ?? _data);
    }
}